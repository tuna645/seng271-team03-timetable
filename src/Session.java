public class Session {
    private Course course;
    private char type;
    private int hours;
    private TimeSlot assignedSlot;
    private Room assignedRoom;
    private TimeSlot fixedTime;
    private boolean fixedTimeMandatory;
    private Room requiredRoom;
    private boolean requiredRoomMandatory;
    private String unscheduledType;
    private String unscheduledReason;

    public Session(Course course, char type, int hours) {
        this.course = course;
        this.type = type;
        this.hours = hours;
        this.assignedSlot = null;
        this.assignedRoom = null;
        this.fixedTime = null;
        this.fixedTimeMandatory = false;
        this.requiredRoom = null;
        this.requiredRoomMandatory = false;
        this.unscheduledType = null;
        this.unscheduledReason = null;
    }

    public String getName() {
        return course.getCode() + "-" + type;
    }

    public String getRequiredRoomType() {
        return type == 'L' ? "Laboratory" : "Classroom";
    }

    public boolean isScheduled() {
        return assignedSlot != null && assignedRoom != null;
    }

    public Course getCourse() {
        return course;
    }

    public char getType() {
        return type;
    }

    public int getHours() {
        return hours;
    }

    public TimeSlot getAssignedSlot() {
        return assignedSlot;
    }

    public void setAssignedSlot(TimeSlot assignedSlot) {
        this.assignedSlot = assignedSlot;
    }

    public Room getAssignedRoom() {
        return assignedRoom;
    }

    public void setAssignedRoom(Room assignedRoom) {
        this.assignedRoom = assignedRoom;
    }

    public TimeSlot getFixedTime() {
        return fixedTime;
    }

    public void setFixedTime(TimeSlot fixedTime) {
        this.fixedTime = fixedTime;
    }

    public boolean isFixedTimeMandatory() {
        return fixedTimeMandatory;
    }

    public void setFixedTimeMandatory(boolean fixedTimeMandatory) {
        this.fixedTimeMandatory = fixedTimeMandatory;
    }

    public Room getRequiredRoom() {
        return requiredRoom;
    }

    public void setRequiredRoom(Room requiredRoom) {
        this.requiredRoom = requiredRoom;
    }

    public boolean isRequiredRoomMandatory() {
        return requiredRoomMandatory;
    }

    public void setRequiredRoomMandatory(boolean requiredRoomMandatory) {
        this.requiredRoomMandatory = requiredRoomMandatory;
    }

    public String getUnscheduledType() {
        return unscheduledType;
    }

    public void setUnscheduledType(String unscheduledType) {
        this.unscheduledType = unscheduledType;
    }

    public String getUnscheduledReason() {
        return unscheduledReason;
    }

    public void setUnscheduledReason(String unscheduledReason) {
        this.unscheduledReason = unscheduledReason;
    }
}
