import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Timetable {
    private static final String[] DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri"};
    private List<Session> scheduledSessions;

    public Timetable() {
        this.scheduledSessions = new ArrayList<>();
    }

    public void assign(Session session, TimeSlot slot, Room room) {
        session.setAssignedSlot(slot);
        session.setAssignedRoom(room);
        session.setUnscheduledType(null);
        session.setUnscheduledReason(null);
        if (!scheduledSessions.contains(session)) {
            scheduledSessions.add(session);
        }
    }

    public void remove(Session session) {
        session.setAssignedSlot(null);
        session.setAssignedRoom(null);
        scheduledSessions.remove(session);
    }

    public void clear() {
        for (Session s : scheduledSessions) {
            s.setAssignedSlot(null);
            s.setAssignedRoom(null);
        }
        scheduledSessions.clear();
    }

    private boolean overlaps(Session existing, TimeSlot slot, int hours) {
        TimeSlot assigned = existing.getAssignedSlot();
        if (assigned == null || !assigned.getDay().equalsIgnoreCase(slot.getDay())) {
            return false;
        }
        int existingStart = assigned.getStartHour();
        int existingEnd = existingStart + existing.getHours();
        int newStart = slot.getStartHour();
        int newEnd = newStart + hours;
        return Math.max(existingStart, newStart) < Math.min(existingEnd, newEnd);
    }

    public boolean isRoomFree(Room room, TimeSlot slot, int hours) {
        if (room == null) {
            return false;
        }
        if (!room.isAvailableForBlock(slot, hours)) {
            return false;
        }
        for (Session s : scheduledSessions) {
            if (s.getAssignedRoom() != null && s.getAssignedRoom().getId().equalsIgnoreCase(room.getId())) {
                if (overlaps(s, slot, hours)) {
                    return false;
                }
            }
        }
        return true;
    }

    public boolean isInstructorFree(Instructor instructor, TimeSlot slot, int hours) {
        if (instructor == null) {
            return false;
        }
        for (Session s : scheduledSessions) {
            if (s.getCourse().getInstructorId().equals(instructor.getId())) {
                if (overlaps(s, slot, hours)) {
                    return false;
                }
            }
        }
        return true;
    }

    public boolean isYearGroupFree(int year, TimeSlot slot, int hours) {
        for (Session s : scheduledSessions) {
            if (s.getCourse().getYear() == year) {
                if (overlaps(s, slot, hours)) {
                    return false;
                }
            }
        }
        return true;
    }

    public List<Session> getScheduledSessions() {
        return scheduledSessions;
    }

    private String findInstructorName(String instructorId, List<Instructor> instructors) {
        for (Instructor inst : instructors) {
            if (inst.getId().equals(instructorId)) {
                return inst.getName();
            }
        }
        return instructorId;
    }

    public String formatGrid(int year, List<Instructor> instructors) {
        StringBuilder sb = new StringBuilder();
        sb.append("============================================================================================================\n");
        sb.append(String.format(" WEEKLY TIMETABLE - YEAR %d%n", year));
        sb.append("============================================================================================================\n");
        sb.append(String.format("%-13s | %-16s | %-16s | %-16s | %-16s | %-16s%n",
                "Time", "Mon", "Tue", "Wed", "Thu", "Fri"));
        sb.append("--------------+------------------+------------------+------------------+------------------+-----------------\n");

        List<Session> yearSessions = new ArrayList<>();
        for (Session s : scheduledSessions) {
            if (s.getCourse().getYear() == year && s.isScheduled()) {
                yearSessions.add(s);
            }
        }

        for (int hour = 9; hour <= 16; hour++) {
            String timeLabel = String.format("%02d:00-%02d:00", hour, hour + 1);
            String[] cells = new String[5];
            for (int d = 0; d < DAYS.length; d++) {
                String cell = "-";
                for (Session s : yearSessions) {
                    TimeSlot slot = s.getAssignedSlot();
                    if (slot.getDay().equalsIgnoreCase(DAYS[d])
                            && hour >= slot.getStartHour()
                            && hour < slot.getStartHour() + s.getHours()) {
                        cell = s.getName() + "(" + s.getAssignedRoom().getId() + ")";
                        break;
                    }
                }
                if (cell.length() > 16) {
                    cell = cell.substring(0, 16);
                }
                cells[d] = cell;
            }
            sb.append(String.format("%-13s | %-16s | %-16s | %-16s | %-16s | %-16s%n",
                    timeLabel, cells[0], cells[1], cells[2], cells[3], cells[4]));
        }

        sb.append("------------------------------------------------------------------------------------------------------------\n");
        sb.append("Course Details:\n");
        yearSessions.sort(Comparator
                .comparingInt((Session s) -> s.getAssignedSlot().getDayIndex())
                .thenComparingInt(s -> s.getAssignedSlot().getStartHour()));

        if (yearSessions.isEmpty()) {
            sb.append("  No sessions scheduled for Year ").append(year).append(".\n");
        } else {
            for (Session s : yearSessions) {
                String instName = findInstructorName(s.getCourse().getInstructorId(), instructors);
                sb.append(String.format("  %-10s | %-34s | %-17s | %-5s | %s%n",
                        s.getName(),
                        s.getCourse().getTitle(),
                        s.getAssignedSlot().formatRange(s.getHours()),
                        s.getAssignedRoom().getId(),
                        instName));
            }
        }
        return sb.toString();
    }

    public void printGrid(int year, List<Instructor> instructors) {
        System.out.print(formatGrid(year, instructors));
    }

    public String formatAllScheduled(List<Instructor> instructors) {
        StringBuilder sb = new StringBuilder();
        sb.append("=========================================================================================\n");
        sb.append(" ALL SCHEDULED SESSIONS\n");
        sb.append("=========================================================================================\n");
        if (scheduledSessions.isEmpty()) {
            sb.append("No sessions are currently scheduled.\n");
            return sb.toString();
        }
        List<Session> sorted = new ArrayList<>(scheduledSessions);
        sorted.sort(Comparator
                .comparingInt((Session s) -> s.getCourse().getYear())
                .thenComparingInt(s -> s.getAssignedSlot().getDayIndex())
                .thenComparingInt(s -> s.getAssignedSlot().getStartHour()));

        sb.append(String.format("%-4s | %-10s | %-32s | %-17s | %-6s | %s%n",
                "Year", "Session", "Course Title", "Time", "Room", "Instructor"));
        sb.append("-----+------------+----------------------------------+-------------------+--------+------------------\n");
        for (Session s : sorted) {
            String instName = findInstructorName(s.getCourse().getInstructorId(), instructors);
            String title = s.getCourse().getTitle();
            if (title.length() > 32) {
                title = title.substring(0, 29) + "...";
            }
            sb.append(String.format("Y%-3d | %-10s | %-32s | %-17s | %-6s | %s%n",
                    s.getCourse().getYear(),
                    s.getName(),
                    title,
                    s.getAssignedSlot().formatRange(s.getHours()),
                    s.getAssignedRoom().getId(),
                    instName));
        }
        return sb.toString();
    }

    public void printAllScheduled(List<Instructor> instructors) {
        System.out.print(formatAllScheduled(instructors));
    }

    public boolean saveToFile(String filePath, List<Instructor> instructors, List<Session> unscheduledSessions, List<String> warnings) {
        File file = new File(filePath);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            for (int year = 1; year <= 4; year++) {
                writer.write(formatGrid(year, instructors));
                writer.newLine();
            }
            writer.write(formatAllScheduled(instructors));
            writer.newLine();
            writer.write("=========================================================================================\n");
            writer.write(" UNSCHEDULED SESSIONS\n");
            writer.write("=========================================================================================\n");
            if (unscheduledSessions.isEmpty()) {
                writer.write("None\n");
            } else {
                for (Session s : unscheduledSessions) {
                    writer.write(String.format("[%s] %s (%d students, %s) - %s%n",
                            s.getUnscheduledType(),
                            s.getName(),
                            s.getCourse().getStudents(),
                            s.getRequiredRoomType(),
                            s.getUnscheduledReason()));
                }
            }
            writer.newLine();
            writer.write("=========================================================================================\n");
            writer.write(" SOFT CONSTRAINT WARNINGS\n");
            writer.write("=========================================================================================\n");
            if (warnings.isEmpty()) {
                writer.write("None\n");
            } else {
                for (String w : warnings) {
                    writer.write(w);
                    writer.newLine();
                }
            }
            return true;
        } catch (IOException e) {
            System.out.println("Error saving timetable to file: " + e.getMessage());
            return false;
        }
    }
}
