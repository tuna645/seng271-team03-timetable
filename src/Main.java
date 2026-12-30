import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        Scheduler scheduler = new Scheduler();
        int choice = -1;

        while (choice != 0) {
            printMenu();
            if (!in.hasNextLine()) {
                break;
            }
            String line = in.nextLine().trim();
            try {
                choice = Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a number from the menu.");
                continue;
            }

            switch (choice) {
                case 1 -> scheduler.loadData();
                case 2 -> scheduler.generateTimetable();
                case 3 -> handleViewByYear(in, scheduler);
                case 4 -> scheduler.getTimetable().printAllScheduled(scheduler.getInstructors());
                case 5 -> scheduler.printUnscheduledAndWarnings();
                case 6 -> handleModifyOrRemove(in, scheduler);
                case 7 -> handleClassroomRequest(in, scheduler);
                case 8 -> handleSaveTimetable(scheduler);
                case 0 -> System.out.println("Goodbye.");
                default -> System.out.println("Unknown option: " + choice + ". Please select 0-8.");
            }
        }
        in.close();
    }

    private static void handleViewByYear(Scanner in, Scheduler scheduler) {
        System.out.print("Enter year group (1-4): ");
        if (!in.hasNextLine()) {
            return;
        }
        String raw = in.nextLine().trim();
        try {
            int year = Integer.parseInt(raw);
            if (year < 1 || year > 4) {
                System.out.println("Invalid year group. Please enter 1, 2, 3, or 4.");
                return;
            }
            scheduler.getTimetable().printGrid(year, scheduler.getInstructors());
            for (Session s : scheduler.getUnscheduledSessions()) {
                if (s.getCourse().getYear() == year) {
                    System.out.println("Not scheduled for Year " + year + ": "
                            + s.getName() + " (" + s.getHours() + " h) -> see option 5");
                }
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid year group. Please enter a number between 1 and 4.");
        }
    }

    private static void handleModifyOrRemove(Scanner in, Scheduler scheduler) {
        List<Session> scheduled = scheduler.getTimetable().getScheduledSessions();
        if (scheduled.isEmpty()) {
            System.out.println("No scheduled sessions to modify or remove.");
            return;
        }
        scheduler.getTimetable().printAllScheduled(scheduler.getInstructors());
        System.out.print("Enter session name to modify/remove (e.g. SENG101-T): ");
        if (!in.hasNextLine()) {
            return;
        }
        String sessionName = in.nextLine().trim();
        Session target = scheduler.findSessionByName(sessionName);
        if (target == null || !target.isScheduled()) {
            System.out.println("Scheduled session not found: " + sessionName);
            return;
        }

        System.out.println("Current assignment: " + target.getName()
                + " | " + target.getAssignedSlot().formatRange(target.getHours())
                + " | Room " + target.getAssignedRoom().getId());
        System.out.println("1. Move / Modify assignment");
        System.out.println("2. Remove assignment");
        System.out.print("Select action (1 or 2): ");
        if (!in.hasNextLine()) {
            return;
        }
        String action = in.nextLine().trim();

        if (action.equals("2")) {
            scheduler.getTimetable().remove(target);
            target.setUnscheduledType("MANUAL");
            target.setUnscheduledReason("Manually removed by user.");
            if (!scheduler.getUnscheduledSessions().contains(target)) {
                scheduler.getUnscheduledSessions().add(target);
            }
            System.out.println("Assignment removed for " + target.getName() + ".");
            return;
        }

        if (!action.equals("1")) {
            System.out.println("Invalid action. Returning to menu.");
            return;
        }

        System.out.print("Enter new day (Mon, Tue, Wed, Thu, Fri): ");
        if (!in.hasNextLine()) {
            return;
        }
        String day = TimeSlot.normalizeDay(in.nextLine().trim());
        if (day == null) {
            System.out.println("Invalid day. Modification rejected.");
            return;
        }

        System.out.print("Enter new start hour (9-16): ");
        if (!in.hasNextLine()) {
            return;
        }
        int startHour;
        try {
            startHour = Integer.parseInt(in.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("Invalid start hour. Modification rejected.");
            return;
        }

        System.out.print("Enter new room ID: ");
        if (!in.hasNextLine()) {
            return;
        }
        String roomId = in.nextLine().trim();
        Room newRoom = scheduler.findRoomById(roomId);
        if (newRoom == null) {
            System.out.println("Room not found: " + roomId + ". Modification rejected.");
            return;
        }

        TimeSlot oldSlot = target.getAssignedSlot();
        Room oldRoom = target.getAssignedRoom();
        TimeSlot newSlot = new TimeSlot(day, startHour);

        scheduler.getTimetable().remove(target);
        String violation = scheduler.getHardConstraintViolation(target, newSlot, newRoom);
        if (violation != null) {
            scheduler.getTimetable().assign(target, oldSlot, oldRoom);
            System.out.println(violation);
            System.out.println("Modification rejected. Previous assignment preserved.");
            return;
        }

        List<String> softWarnings = scheduler.checkSoftConstraints(target, newSlot);
        if (!softWarnings.isEmpty()) {
            System.out.println("Soft constraint warnings detected for this change:");
            for (String w : softWarnings) {
                System.out.println("  " + w);
            }
            System.out.print("Proceed anyway? (y/n): ");
            if (!in.hasNextLine()) {
                scheduler.getTimetable().assign(target, oldSlot, oldRoom);
                return;
            }
            String confirm = in.nextLine().trim();
            if (!confirm.equalsIgnoreCase("y") && !confirm.equalsIgnoreCase("yes")) {
                scheduler.getTimetable().assign(target, oldSlot, oldRoom);
                System.out.println("Modification cancelled. Previous assignment preserved.");
                return;
            }
            scheduler.getWarnings().addAll(softWarnings);
        }

        scheduler.getTimetable().assign(target, newSlot, newRoom);
        System.out.println("Updated assignment: " + target.getName()
                + " -> " + newSlot.formatRange(target.getHours())
                + " in " + newRoom.getId());
    }

    private static void handleClassroomRequest(Scanner in, Scheduler scheduler) {
        List<Session> noRoomSessions = scheduler.getNoRoomSessions();
        if (noRoomSessions.isEmpty()) {
            System.out.println("No sessions currently require a classroom request (NO ROOM).");
            return;
        }

        System.out.println("Sessions with NO ROOM:");
        for (int i = 0; i < noRoomSessions.size(); i++) {
            Session s = noRoomSessions.get(i);
            System.out.println(String.format("  %d. %s (Students: %d, Required: %s)",
                    i + 1, s.getName(), s.getCourse().getStudents(), s.getRequiredRoomType()));
        }
        System.out.print("Select a session number: ");
        if (!in.hasNextLine()) {
            return;
        }
        int idx;
        try {
            idx = Integer.parseInt(in.nextLine().trim()) - 1;
        } catch (NumberFormatException e) {
            System.out.println("Invalid selection.");
            return;
        }
        if (idx < 0 || idx >= noRoomSessions.size()) {
            System.out.println("Selection out of range.");
            return;
        }

        Session selected = noRoomSessions.get(idx);
        String draft = scheduler.buildClassroomRequestDraft(selected);
        System.out.println("--------------------------------------------------");
        System.out.print(draft);
        System.out.println("--------------------------------------------------");
        System.out.print("Save this draft to output/classroom_request_" + selected.getCourse().getCode() + ".txt? (y/n): ");
        if (!in.hasNextLine()) {
            return;
        }
        String confirm = in.nextLine().trim();
        if (confirm.equalsIgnoreCase("y") || confirm.equalsIgnoreCase("yes")) {
            if (scheduler.saveClassroomRequestDraft(selected, draft)) {
                System.out.println("Saved to output/classroom_request_" + selected.getCourse().getCode() + ".txt");
            }
        } else {
            System.out.println("Draft not saved.");
        }
    }

    private static void handleSaveTimetable(Scheduler scheduler) {
        if (scheduler.getTimetable().getScheduledSessions().isEmpty()
                && scheduler.getUnscheduledSessions().isEmpty()) {
            System.out.println("No timetable data to save. Please load data and generate timetable first.");
            return;
        }
        String path = "output/timetable.txt";
        if (scheduler.getTimetable().saveToFile(path,
                scheduler.getInstructors(),
                scheduler.getUnscheduledSessions(),
                scheduler.getWarnings())) {
            System.out.println("Timetable saved to " + path);
        }
    }

    private static void printMenu() {
        System.out.println("==================================================");
        System.out.println(" DEPARTMENT COURSE TIMETABLE MANAGEMENT SYSTEM");
        System.out.println(" Software Engineering Department");
        System.out.println("==================================================");
        System.out.println(" 1. Load input data");
        System.out.println(" 2. Generate timetable automatically");
        System.out.println(" 3. View timetable by year group");
        System.out.println(" 4. View all scheduled sessions");
        System.out.println(" 5. View unscheduled sessions and warnings");
        System.out.println(" 6. Modify / remove an assignment");
        System.out.println(" 7. Generate classroom request email");
        System.out.println(" 8. Save timetable to file");
        System.out.println(" 0. Exit");
        System.out.println("--------------------------------------------------");
        System.out.print("Select an option: ");
    }
}
