import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Instructor {
    private String id;
    private String name;
    private List<TimeSlot> unavailableSlots;
    private String preferredSlots;
    private List<TimeSlot> preferredSlotList;

    public Instructor(String id, String name, String preferredSlots) {
        this.id = id;
        this.name = name;
        this.preferredSlots = preferredSlots == null ? "none" : preferredSlots.trim();
        this.unavailableSlots = new ArrayList<>();
        this.preferredSlotList = new ArrayList<>();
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

    public void addPreferredSlot(TimeSlot slot) {
        if (slot != null && !this.preferredSlotList.contains(slot)) {
            this.preferredSlotList.add(slot);
        }
    }

    public boolean hasPreference() {
        if (preferredSlots == null || preferredSlots.isBlank() || preferredSlots.equalsIgnoreCase("none")) {
            return false;
        }
        return true;
    }

    public boolean prefersBlock(TimeSlot startSlot, int hours) {
        if (!hasPreference()) {
            return true;
        }
        String pref = preferredSlots.trim().toLowerCase(Locale.ROOT);
        if (pref.equals("morning")) {
            return startSlot.getStartHour() >= 9 && (startSlot.getStartHour() + hours) <= 12;
        }
        if (pref.equals("afternoon")) {
            return startSlot.getStartHour() >= 12 && (startSlot.getStartHour() + hours) <= 17;
        }
        if (!preferredSlotList.isEmpty()) {
            for (int h = 0; h < hours; h++) {
                TimeSlot current = new TimeSlot(startSlot.getDay(), startSlot.getStartHour() + h);
                if (!preferredSlotList.contains(current)) {
                    return false;
                }
            }
            return true;
        }
        return true;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<TimeSlot> getUnavailableSlots() {
        return unavailableSlots;
    }

    public String getPreferredSlots() {
        return preferredSlots;
    }

    public void setPreferredSlots(String preferredSlots) {
        this.preferredSlots = preferredSlots;
    }

    public List<TimeSlot> getPreferredSlotList() {
        return preferredSlotList;
    }
}
