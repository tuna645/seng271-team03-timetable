import java.util.Locale;
import java.util.Objects;

public class TimeSlot {
    private String day;
    private int startHour;

    public TimeSlot(String day, int startHour) {
        String normalized = normalizeDay(day);
        this.day = normalized != null ? normalized : day;
        this.startHour = startHour;
    }

    public static String normalizeDay(String raw) {
        if (raw == null) {
            return null;
        }
        String cleaned = raw.trim().toLowerCase(Locale.ROOT);
        return switch (cleaned) {
            case "mon", "monday" -> "Mon";
            case "tue", "tues", "tuesday" -> "Tue";
            case "wed", "wednesday" -> "Wed";
            case "thu", "thur", "thurs", "thursday" -> "Thu";
            case "fri", "friday" -> "Fri";
            default -> null;
        };
    }

    public int getDayIndex() {
        if (day == null) {
            return -1;
        }
        return switch (day) {
            case "Mon" -> 0;
            case "Tue" -> 1;
            case "Wed" -> 2;
            case "Thu" -> 3;
            case "Fri" -> 4;
            default -> -1;
        };
    }

    public String getDay() {
        return day;
    }

    public int getStartHour() {
        return startHour;
    }

    public String formatRange(int hours) {
        return String.format("%s %02d:00-%02d:00", day, startHour, startHour + hours);
    }

    @Override
    public String toString() {
        return String.format("%s %02d:00-%02d:00", day, startHour, startHour + 1);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        TimeSlot timeSlot = (TimeSlot) o;
        return startHour == timeSlot.startHour
                && day != null
                && timeSlot.day != null
                && day.equalsIgnoreCase(timeSlot.day);
    }

    @Override
    public int hashCode() {
        return Objects.hash(day == null ? null : day.toLowerCase(Locale.ROOT), startHour);
    }
}
