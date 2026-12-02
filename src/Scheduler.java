import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class Scheduler {
    private static final String[] DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri"};

    private List<Course> courses;
    private List<Instructor> instructors;
    private List<Room> rooms;
    private Timetable timetable;
    private List<Session> unscheduledSessions;
    private List<String> warnings;
    private boolean dataLoaded;

    public Scheduler() {
        this.courses = new ArrayList<>();
        this.instructors = new ArrayList<>();
        this.rooms = new ArrayList<>();
        this.timetable = new Timetable();
        this.unscheduledSessions = new ArrayList<>();
        this.warnings = new ArrayList<>();
        this.dataLoaded = false;
    }

    public boolean loadData() {
        courses.clear();
        instructors.clear();
        rooms.clear();
        timetable.clear();
        unscheduledSessions.clear();
        warnings.clear();
        dataLoaded = false;

        if (!loadInstructors("data/instructors.txt")) {
            return false;
        }
        if (!loadRooms("data/rooms.csv")) {
            return false;
        }
        if (!loadCourses("data/courses.csv")) {
            return false;
        }
        if (!loadConstraints("data/constraints.txt")) {
            return false;
        }

        dataLoaded = true;
        System.out.println(String.format("Data loaded: %d instructors, %d rooms, %d courses.",
                instructors.size(), rooms.size(), courses.size()));
        return true;
    }

    public boolean loadInstructors(String filePath) {
        File file = new File(filePath);
        if (!file.exists()) {
            System.out.println("Error: File not found: " + filePath);
            return false;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNum = 0;
            while ((line = br.readLine()) != null) {
                lineNum++;
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                String[] parts = trimmed.split(";", -1);
                if (parts.length < 4) {
                    System.out.println(String.format("instructors.txt, line %d: missing field -> record skipped (%s)",
                            lineNum, trimmed));
                    continue;
                }
                String id = parts[0].trim();
                String name = parts[1].trim();
                String unavailRaw = parts[2].trim();
                String prefRaw = parts[3].trim();

                if (id.isEmpty() || name.isEmpty()) {
                    System.out.println(String.format("instructors.txt, line %d: empty id or name -> record skipped",
                            lineNum));
                    continue;
                }

                Instructor instructor = new Instructor(id, name, prefRaw);
                if (!unavailRaw.isEmpty() && !unavailRaw.equalsIgnoreCase("none")) {
                    parseUnavailableExpression(unavailRaw, instructor, "instructors.txt", lineNum);
                }
                if (!prefRaw.isEmpty() && !prefRaw.equalsIgnoreCase("none")
                        && !prefRaw.equalsIgnoreCase("morning")
                        && !prefRaw.equalsIgnoreCase("afternoon")) {
                    parsePreferredExpression(prefRaw, instructor, "instructors.txt", lineNum);
                }
                instructors.add(instructor);
            }
            return true;
        } catch (IOException e) {
            System.out.println("Error reading " + filePath + ": " + e.getMessage());
            return false;
        }
    }

    private void parseUnavailableExpression(String expr, Instructor instructor, String fileName, int lineNum) {
        String[] tokens = expr.split(",");
        for (String token : tokens) {
            String part = token.trim();
            if (part.isEmpty()) {
                continue;
            }
            if (part.contains(" ")) {
                List<TimeSlot> parsed = parseSlotRange(part);
                if (parsed.isEmpty()) {
                    System.out.println(String.format("%s, line %d: invalid slot format '%s' -> ignored",
                            fileName, lineNum, part));
                } else {
                    for (TimeSlot slot : parsed) {
                        instructor.addUnavailableSlot(slot);
                    }
                }
            } else {
                String day = TimeSlot.normalizeDay(part);
                if (day == null) {
                    System.out.println(String.format("%s, line %d: invalid day '%s' -> ignored",
                            fileName, lineNum, part));
                } else {
                    for (int h = 9; h <= 16; h++) {
                        instructor.addUnavailableSlot(new TimeSlot(day, h));
                    }
                }
            }
        }
    }

    private void parsePreferredExpression(String expr, Instructor instructor, String fileName, int lineNum) {
        String[] tokens = expr.split(",");
        for (String token : tokens) {
            String part = token.trim();
            if (part.isEmpty()) {
                continue;
            }
            if (part.contains(" ")) {
                List<TimeSlot> parsed = parseSlotRange(part);
                if (parsed.isEmpty()) {
                    System.out.println(String.format("%s, line %d: invalid preferred slot '%s' -> ignored",
                            fileName, lineNum, part));
                } else {
                    for (TimeSlot slot : parsed) {
                        instructor.addPreferredSlot(slot);
                    }
                }
            } else {
                String day = TimeSlot.normalizeDay(part);
                if (day != null) {
                    for (int h = 9; h <= 16; h++) {
                        instructor.addPreferredSlot(new TimeSlot(day, h));
                    }
                }
            }
        }
    }

    private List<TimeSlot> parseSlotRange(String text) {
        List<TimeSlot> slots = new ArrayList<>();
        String[] parts = text.trim().split("\\s+");
        if (parts.length != 2) {
            return slots;
        }
        String day = TimeSlot.normalizeDay(parts[0]);
        if (day == null) {
            return slots;
        }
        String[] range = parts[1].split("-");
        if (range.length != 2) {
            return slots;
        }
        try {
            int startHour = parseHour(range[0]);
            int endHour = parseHour(range[1]);
            if (startHour < 9 || endHour > 17 || startHour >= endHour) {
                return slots;
            }
            for (int h = startHour; h < endHour; h++) {
                slots.add(new TimeSlot(day, h));
            }
        } catch (NumberFormatException e) {
            return new ArrayList<>();
        }
        return slots;
    }

    private int parseHour(String hhmm) {
        String cleaned = hhmm.trim();
        if (cleaned.contains(":")) {
            String[] pieces = cleaned.split(":");
            return Integer.parseInt(pieces[0].trim());
        }
        return Integer.parseInt(cleaned);
    }

    public boolean loadRooms(String filePath) {
        File file = new File(filePath);
        if (!file.exists()) {
            System.out.println("Error: File not found: " + filePath);
            return false;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNum = 0;
            while ((line = br.readLine()) != null) {
                lineNum++;
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (lineNum == 1 && trimmed.toLowerCase(Locale.ROOT).startsWith("id,")) {
                    continue;
                }
                String[] parts = trimmed.split(",", -1);
                if (parts.length < 3) {
                    System.out.println(String.format("rooms.csv, line %d: missing field -> record skipped (%s)",
                            lineNum, trimmed));
                    continue;
                }
                String id = parts[0].trim();
                String type = parts[1].trim();
                String capStr = parts[2].trim();

                if (id.isEmpty()) {
                    System.out.println(String.format("rooms.csv, line %d: empty room id -> line skipped", lineNum));
                    continue;
                }
                if (!type.equalsIgnoreCase("Classroom") && !type.equalsIgnoreCase("Laboratory")) {
                    System.out.println(String.format("rooms.csv, line %d: invalid room type '%s' -> line skipped",
                            lineNum, type));
                    continue;
                }
                int capacity;
                try {
                    capacity = Integer.parseInt(capStr);
                } catch (NumberFormatException e) {
                    System.out.println(String.format("rooms.csv, line %d: invalid value '%s' -> line skipped",
                            lineNum, capStr));
                    continue;
                }
                if (capacity <= 0) {
                    System.out.println(String.format("rooms.csv, line %d: capacity must be > 0 -> line skipped",
                            lineNum));
                    continue;
                }
                String normalizedType = type.equalsIgnoreCase("Laboratory") ? "Laboratory" : "Classroom";
                rooms.add(new Room(id, normalizedType, capacity));
            }
            return true;
        } catch (IOException e) {
            System.out.println("Error reading " + filePath + ": " + e.getMessage());
            return false;
        }
    }

    public boolean loadCourses(String filePath) {
        File file = new File(filePath);
        if (!file.exists()) {
            System.out.println("Error: File not found: " + filePath);
            return false;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNum = 0;
            while ((line = br.readLine()) != null) {
                lineNum++;
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (lineNum == 1 && trimmed.toLowerCase(Locale.ROOT).startsWith("code,")) {
                    continue;
                }
                String[] parts = trimmed.split(",", -1);
                if (parts.length < 7) {
                    System.out.println(String.format("courses.csv, line %d: missing field -> record skipped (%s)",
                            lineNum, trimmed));
                    continue;
                }
                String code = parts[0].trim();
                String title = parts[1].trim();
                String yearStr = parts[2].trim();
                String instructorId = parts[3].trim();
                String theoryStr = parts[4].trim();
                String labStr = parts[5].trim();
                String studentsStr = parts[6].trim();

                int year;
                int theoryHours;
                int labHours;
                int students;

                try {
                    year = Integer.parseInt(yearStr);
                } catch (NumberFormatException e) {
                    System.out.println(String.format("courses.csv, line %d: invalid value '%s' -> line skipped",
                            lineNum, yearStr));
                    continue;
                }
                try {
                    theoryHours = Integer.parseInt(theoryStr);
                } catch (NumberFormatException e) {
                    System.out.println(String.format("courses.csv, line %d: invalid value '%s' -> line skipped",
                            lineNum, theoryStr));
                    continue;
                }
                try {
                    labHours = Integer.parseInt(labStr);
                } catch (NumberFormatException e) {
                    System.out.println(String.format("courses.csv, line %d: invalid value '%s' -> line skipped",
                            lineNum, labStr));
                    continue;
                }
                try {
                    students = Integer.parseInt(studentsStr);
                } catch (NumberFormatException e) {
                    System.out.println(String.format("courses.csv, line %d: invalid value '%s' -> line skipped",
                            lineNum, studentsStr));
                    continue;
                }

                if (year < 1 || year > 4 || theoryHours < 0 || labHours < 0 || students <= 0) {
                    System.out.println(String.format("courses.csv, line %d: out-of-range numeric value -> line skipped",
                            lineNum));
                    continue;
                }
                if (findInstructorById(instructorId) == null) {
                    System.out.println(String.format("courses.csv, line %d: Warning: Instructor '%s' not found -> line skipped",
                            lineNum, instructorId));
                    continue;
                }

                courses.add(new Course(code, title, year, instructorId, theoryHours, labHours, students));
            }
            return true;
        } catch (IOException e) {
            System.out.println("Error reading " + filePath + ": " + e.getMessage());
            return false;
        }
    }

    public boolean loadConstraints(String filePath) {
        File file = new File(filePath);
        if (!file.exists()) {
            System.out.println("Error: File not found: " + filePath);
            return false;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNum = 0;
            while ((line = br.readLine()) != null) {
                lineNum++;
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                String[] parts = trimmed.split(";", -1);
                if (parts.length < 4) {
                    System.out.println(String.format("constraints.txt, line %d: missing field -> record skipped (%s)",
                            lineNum, trimmed));
                    continue;
                }
                String targetRef = parts[0].trim();
                String requestType = parts[1].trim().toUpperCase(Locale.ROOT);
                String details = parts[2].trim();
                String priority = parts[3].trim().toUpperCase(Locale.ROOT);

                if (!priority.equals("MANDATORY") && !priority.equals("PREFERRED")) {
                    System.out.println(String.format("constraints.txt, line %d: invalid priority '%s' -> line skipped",
                            lineNum, priority));
                    continue;
                }

                Session targetSession = findSessionByName(targetRef);
                Course targetCourse = targetSession != null ? targetSession.getCourse() : findCourseByCode(targetRef);
                if (targetCourse == null) {
                    System.out.println(String.format("constraints.txt, line %d: Warning: Course/Session '%s' not found -> ignored",
                            lineNum, targetRef));
                    continue;
                }

                boolean isMandatory = priority.equals("MANDATORY");
                switch (requestType) {
                    case "FIXED_TIME" -> {
                        if (targetSession == null) {
                            targetSession = targetCourse.getTheorySession();
                        }
                        if (targetSession == null) {
                            System.out.println(String.format("constraints.txt, line %d: Warning: Session '%s' not found -> ignored",
                                    lineNum, targetRef));
                            continue;
                        }
                        List<TimeSlot> slots = parseSlotRange(details);
                        if (slots.isEmpty()) {
                            System.out.println(String.format("constraints.txt, line %d: invalid time range '%s' -> ignored",
                                    lineNum, details));
                            continue;
                        }
                        if (slots.size() != targetSession.getHours()) {
                            System.out.println(String.format("constraints.txt, line %d: fixed time duration (%d h) does not match %s (%d h) -> ignored",
                                    lineNum, slots.size(), targetSession.getName(), targetSession.getHours()));
                            continue;
                        }
                        targetSession.setFixedTime(slots.get(0));
                        targetSession.setFixedTimeMandatory(isMandatory);
                    }
                    case "SPECIFIC_ROOM" -> {
                        if (targetSession == null) {
                            targetSession = targetCourse.getTheorySession();
                        }
                        Room room = findRoomById(details);
                        if (room == null) {
                            System.out.println(String.format("constraints.txt, line %d: Warning: Room '%s' not found -> ignored",
                                    lineNum, details));
                            continue;
                        }
                        if (targetSession != null) {
                            targetSession.setRequiredRoom(room);
                            targetSession.setRequiredRoomMandatory(isMandatory);
                        }
                    }
                    case "INST_UNAVAILABLE" -> {
                        Instructor instructor = findInstructorById(targetCourse.getInstructorId());
                        if (instructor != null) {
                            parseUnavailableExpression(details, instructor, "constraints.txt", lineNum);
                        }
                    }
                    case "LAB_BEFORE_THEORY" -> {
                        targetCourse.setLabBeforeTheoryAllowed(Boolean.parseBoolean(details));
                    }
                    default -> System.out.println(String.format("constraints.txt, line %d: unknown request type '%s' -> ignored",
                            lineNum, requestType));
                }
            }
            return true;
        } catch (IOException e) {
            System.out.println("Error reading " + filePath + ": " + e.getMessage());
            return false;
        }
    }

    public Instructor findInstructorById(String id) {
        for (Instructor inst : instructors) {
            if (inst.getId().equals(id)) {
                return inst;
            }
        }
        return null;
    }

    public Room findRoomById(String id) {
        for (Room room : rooms) {
            if (room.getId().equalsIgnoreCase(id)) {
                return room;
            }
        }
        return null;
    }

    public Course findCourseByCode(String code) {
        for (Course c : courses) {
            if (c.getCode().equalsIgnoreCase(code)) {
                return c;
            }
        }
        return null;
    }

    public Session findSessionByName(String name) {
        for (Course c : courses) {
            for (Session s : c.getSessions()) {
                if (s.getName().equalsIgnoreCase(name)) {
                    return s;
                }
            }
        }
        return null;
    }

    public boolean checkWorkingHours(TimeSlot slot, int hours) {
        if (slot == null || slot.getDayIndex() < 0) {
            return false;
        }
        return slot.getStartHour() >= 9 && (slot.getStartHour() + hours) <= 17;
    }

    public String getHardConstraintViolation(Session session, TimeSlot slot, Room room) {
        if (session == null || slot == null || room == null) {
            return "[FAIL] Invalid session, slot, or room.";
        }
        if (!checkWorkingHours(slot, session.getHours())) {
            return "[FAIL] Working hours: Session must end by 17:00.";
        }
        if (!room.hasCapacityFor(session)) {
            return "[FAIL] HC-05: Room capacity is smaller than student count.";
        }
        if (!room.matchesTypeFor(session)) {
            return "[FAIL] HC-06: Room type does not match session type.";
        }
        if (!room.isAvailableForBlock(slot, session.getHours())) {
            return "[FAIL] HC-09: Room is unavailable during this slot.";
        }
        if (!timetable.isRoomFree(room, slot, session.getHours())) {
            return "[FAIL] Room conflict: Room is already occupied at this time.";
        }
        Instructor instructor = findInstructorById(session.getCourse().getInstructorId());
        if (instructor == null || !instructor.isAvailableForBlock(slot, session.getHours())) {
            return "[FAIL] HC-07: Instructor is unavailable at this time.";
        }
        if (!timetable.isInstructorFree(instructor, slot, session.getHours())) {
            return "[FAIL] Instructor conflict: Instructor is already teaching another course.";
        }
        if (!timetable.isYearGroupFree(session.getCourse().getYear(), slot, session.getHours())) {
            return "[FAIL] Year conflict: Year group already has a session at this time.";
        }
        if (session.isFixedTimeMandatory() && session.getFixedTime() != null
                && !slot.equals(session.getFixedTime())) {
            return "[FAIL] HC-08: Fixed-time request cannot be satisfied.";
        }
        if (session.isRequiredRoomMandatory() && session.getRequiredRoom() != null
                && !room.getId().equalsIgnoreCase(session.getRequiredRoom().getId())) {
            return "[FAIL] HC-08: Specific room requirement (" + session.getRequiredRoom().getId() + ") violated.";
        }
        return null;
    }

    public boolean checkHardConstraints(Session session, TimeSlot slot, Room room) {
        return getHardConstraintViolation(session, slot, room) == null;
    }

    public List<String> checkSoftConstraints(Session session, TimeSlot slot) {
        List<String> found = new ArrayList<>();
        Course course = session.getCourse();

        if (!course.isLabBeforeTheoryAllowed()) {
            Session theory = course.getTheorySession();
            Session lab = course.getLabSession();
            if (theory != null && lab != null && theory.isScheduled() && lab.isScheduled()) {
                int theoryOrder = theory.getAssignedSlot().getDayIndex() * 24 + theory.getAssignedSlot().getStartHour();
                int labOrder = lab.getAssignedSlot().getDayIndex() * 24 + lab.getAssignedSlot().getStartHour();
                if (labOrder < theoryOrder) {
                    found.add(String.format("[WARN] SC-01: Laboratory session %s is scheduled before theoretical session %s.",
                            lab.getName(), theory.getName()));
                }
            }
        }

        Instructor instructor = findInstructorById(course.getInstructorId());
        if (instructor != null && instructor.hasPreference() && !instructor.prefersBlock(slot, session.getHours())) {
            found.add(String.format("[WARN] SC-02: Instructor %s prefers %s hours; %s placed at %s.",
                    instructor.getName(), instructor.getPreferredSlots(), session.getName(), slot.formatRange(session.getHours())));
        }

        List<Integer> occupiedHours = new ArrayList<>();
        for (int h = 0; h < session.getHours(); h++) {
            occupiedHours.add(slot.getStartHour() + h);
        }
        for (Session existing : timetable.getScheduledSessions()) {
            if (existing != session && existing.getCourse().getYear() == course.getYear()
                    && existing.getAssignedSlot() != null
                    && existing.getAssignedSlot().getDay().equalsIgnoreCase(slot.getDay())) {
                for (int h = 0; h < existing.getHours(); h++) {
                    int hr = existing.getAssignedSlot().getStartHour() + h;
                    if (!occupiedHours.contains(hr)) {
                        occupiedHours.add(hr);
                    }
                }
            }
        }
        Collections.sort(occupiedHours);
        for (int i = 1; i < occupiedHours.size(); i++) {
            int gap = occupiedHours.get(i) - occupiedHours.get(i - 1) - 1;
            if (gap >= 3) {
                found.add(String.format("[WARN] SC-03: Year %d has a %d-hour gap on %s.",
                        course.getYear(), gap, slot.getDay()));
                break;
            }
        }

        return found;
    }

    public void generateTimetable() {
        if (!dataLoaded) {
            System.out.println("Please load input data first (Option 1).");
            return;
        }
        timetable.clear();
        unscheduledSessions.clear();
        warnings.clear();

        for (Course c : courses) {
            for (Session s : c.getSessions()) {
                s.setAssignedSlot(null);
                s.setAssignedRoom(null);
                s.setUnscheduledType(null);
                s.setUnscheduledReason(null);
            }
        }

        scheduleFixedSessions();
        scheduleRemainingSessions();

        System.out.println(String.format("Timetable generation completed: %d scheduled, %d unscheduled, %d warnings.",
                timetable.getScheduledSessions().size(), unscheduledSessions.size(), warnings.size()));
    }

    public void scheduleFixedSessions() {
        for (Course c : courses) {
            for (Session s : c.getSessions()) {
                if (!s.isFixedTimeMandatory() || s.getFixedTime() == null) {
                    continue;
                }
                TimeSlot fixedSlot = s.getFixedTime();
                List<Room> candidateRooms = getCandidateRooms(s);
                boolean placed = false;
                String lastFailure = "[FAIL] HC-08: Fixed-time request cannot be satisfied.";

                for (Room room : candidateRooms) {
                    String violation = getHardConstraintViolation(s, fixedSlot, room);
                    if (violation == null) {
                        timetable.assign(s, fixedSlot, room);
                        warnings.addAll(checkSoftConstraints(s, fixedSlot));
                        placed = true;
                        break;
                    }
                    lastFailure = violation;
                }

                if (!placed) {
                    s.setUnscheduledType("CONSTRAINT");
                    s.setUnscheduledReason(lastFailure);
                    unscheduledSessions.add(s);
                }
            }
        }
    }

    public void scheduleRemainingSessions() {
        for (Course c : courses) {
            for (Session s : c.getSessions()) {
                if (s.isScheduled() || unscheduledSessions.contains(s)) {
                    continue;
                }
                List<Room> candidateRooms = getCandidateRooms(s);
                boolean anySuitableRoomExists = false;
                for (Room r : candidateRooms) {
                    if (r.isSuitableFor(s)) {
                        anySuitableRoomExists = true;
                        break;
                    }
                }

                boolean placed = false;
                boolean hadTimeSlotWithFreeInstructorAndYear = false;
                Instructor instructor = findInstructorById(c.getInstructorId());

                for (String day : DAYS) {
                    for (int startHour = 9; startHour <= 17 - s.getHours(); startHour++) {
                        TimeSlot slot = new TimeSlot(day, startHour);
                        if (instructor == null
                                || !instructor.isAvailableForBlock(slot, s.getHours())
                                || !timetable.isInstructorFree(instructor, slot, s.getHours())
                                || !timetable.isYearGroupFree(c.getYear(), slot, s.getHours())) {
                            continue;
                        }
                        hadTimeSlotWithFreeInstructorAndYear = true;
                        for (Room room : candidateRooms) {
                            if (checkHardConstraints(s, slot, room)) {
                                timetable.assign(s, slot, room);
                                warnings.addAll(checkSoftConstraints(s, slot));
                                placed = true;
                                break;
                            }
                        }
                        if (placed) {
                            break;
                        }
                    }
                    if (placed) {
                        break;
                    }
                }

                if (!placed) {
                    if (!anySuitableRoomExists) {
                        s.setUnscheduledType("NO ROOM");
                        s.setUnscheduledReason(String.format("No %s with capacity >= %d available.",
                                s.getRequiredRoomType(), c.getStudents()));
                    } else if (hadTimeSlotWithFreeInstructorAndYear) {
                        s.setUnscheduledType("NO ROOM");
                        s.setUnscheduledReason("All suitable rooms are occupied during available time slots.");
                    } else {
                        s.setUnscheduledType("CONSTRAINT");
                        s.setUnscheduledReason("No conflict-free time slot available for instructor and year group.");
                    }
                    unscheduledSessions.add(s);
                }
            }
        }
    }

    private List<Room> getCandidateRooms(Session session) {
        if (session.isRequiredRoomMandatory() && session.getRequiredRoom() != null) {
            List<Room> single = new ArrayList<>();
            single.add(session.getRequiredRoom());
            return single;
        }
        return rooms;
    }

    public List<Session> getNoRoomSessions() {
        List<Session> result = new ArrayList<>();
        for (Session s : unscheduledSessions) {
            if ("NO ROOM".equals(s.getUnscheduledType())) {
                result.add(s);
            }
        }
        return result;
    }

    public TimeSlot suggestAvailableSlotFor(Session session) {
        Instructor instructor = findInstructorById(session.getCourse().getInstructorId());
        for (String day : DAYS) {
            for (int startHour = 9; startHour <= 17 - session.getHours(); startHour++) {
                TimeSlot slot = new TimeSlot(day, startHour);
                if (instructor != null
                        && instructor.isAvailableForBlock(slot, session.getHours())
                        && timetable.isInstructorFree(instructor, slot, session.getHours())
                        && timetable.isYearGroupFree(session.getCourse().getYear(), slot, session.getHours())) {
                    return slot;
                }
            }
        }
        return null;
    }

    public String buildClassroomRequestDraft(Session session) {
        TimeSlot suggested = suggestAvailableSlotFor(session);
        String suggestedText = suggested != null
                ? suggested.formatRange(session.getHours())
                : "Any weekday slot (09:00-17:00) pending instructor/year alignment";
        Instructor instructor = findInstructorById(session.getCourse().getInstructorId());
        String instructorName = instructor != null ? instructor.getName() : session.getCourse().getInstructorId();

        StringBuilder sb = new StringBuilder();
        sb.append("Subject: Classroom / Laboratory Request for ").append(session.getCourse().getCode()).append("\n\n");
        sb.append("Dear Dean's Office / Timetable Coordinator,\n\n");
        sb.append("We kindly request an additional room allocation for the following course session that could not be placed due to room capacity/availability constraints:\n\n");
        sb.append("  Course Code        : ").append(session.getCourse().getCode()).append("\n");
        sb.append("  Course Title       : ").append(session.getCourse().getTitle()).append("\n");
        sb.append("  Session            : ").append(session.getName()).append(" (").append(session.getHours()).append(" hours)\n");
        sb.append("  Instructor         : ").append(instructorName).append("\n");
        sb.append("  Student Count      : ").append(session.getCourse().getStudents()).append("\n");
        sb.append("  Required Room Type : ").append(session.getRequiredRoomType()).append("\n");
        sb.append("  Suggested Time     : ").append(suggestedText).append("\n\n");
        sb.append("Thank you for your support.\n\n");
        sb.append("Best regards,\n");
        sb.append("Software Engineering Department\n");
        return sb.toString();
    }

    public boolean saveClassroomRequestDraft(Session session, String draftContent) {
        String fileName = "output/classroom_request_" + session.getCourse().getCode() + ".txt";
        File file = new File(fileName);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write(draftContent);
            return true;
        } catch (IOException e) {
            System.out.println("Error saving email draft: " + e.getMessage());
            return false;
        }
    }

    public void printUnscheduledAndWarnings() {
        System.out.println("=========================================================================================");
        System.out.println(" UNSCHEDULED SESSIONS");
        System.out.println("=========================================================================================");
        if (unscheduledSessions.isEmpty()) {
            System.out.println("All sessions have been scheduled.");
        } else {
            for (Session s : unscheduledSessions) {
                System.out.println(String.format("[%s] %s | Students: %d | Required: %s | Reason: %s",
                        s.getUnscheduledType(),
                        s.getName(),
                        s.getCourse().getStudents(),
                        s.getRequiredRoomType(),
                        s.getUnscheduledReason()));
            }
        }
        System.out.println("=========================================================================================");
        System.out.println(" SOFT CONSTRAINT WARNINGS");
        System.out.println("=========================================================================================");
        if (warnings.isEmpty()) {
            System.out.println("No soft constraint warnings.");
        } else {
            for (String w : warnings) {
                System.out.println(w);
            }
        }
    }

    public List<Course> getCourses() {
        return courses;
    }

    public List<Instructor> getInstructors() {
        return instructors;
    }

    public List<Room> getRooms() {
        return rooms;
    }

    public Timetable getTimetable() {
        return timetable;
    }

    public List<Session> getUnscheduledSessions() {
        return unscheduledSessions;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public boolean isDataLoaded() {
        return dataLoaded;
    }
}
