import java.util.ArrayList;
import java.util.List;

public class Room {
    private String id;
    private String type;
    private int capacity;
    private List<TimeSlot> unavailableSlots;

    public Room(String id, String type, int capacity) {
        this.id = id;
        this.type = type;
        this.capacity = capacity;
        this.unavailableSlots = new ArrayList<>();
    }

    public boolean isSuitableFor(Session session) {
        return hasCapacityFor(session) && matchesTypeFor(session);
    }

    public boolean hasCapacityFor(Session session) {
        return this.capacity >= session.getCourse().getStudents();
    }

    public boolean matchesTypeFor(Session session) {
        if (session.getType() == 'T') {
            return this.type.equalsIgnoreCase("Classroom");
        }
        if (session.getType() == 'L') {
            return this.type.equalsIgnoreCase("Laboratory");
        }
        return false;
    }

    public boolean isAvailable(TimeSlot slot) {
        for (TimeSlot unavailable : unavailableSlots) {
            if (unavailable.equals(slot)) {
                return false;
            }
        }
        return true;
    }

    public boolean isAvailableForBlock(TimeSlot startSlot, int hours) {
        for (int h = 0; h < hours; h++) {
            TimeSlot current = new TimeSlot(startSlot.getDay(), startSlot.getStartHour() + h);
            if (!isAvailable(current)) {
                return false;
            }
        }
        return true;
    }

    public void addUnavailableSlot(TimeSlot slot) {
        if (slot != null && !this.unavailableSlots.contains(slot)) {
            this.unavailableSlots.add(slot);
        }
    }

    public String getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public int getCapacity() {
        return capacity;
    }

    public List<TimeSlot> getUnavailableSlots() {
        return unavailableSlots;
    }
}
