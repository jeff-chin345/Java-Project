package models;

public class Timeslot {
    private String supervisorId;
    private String date;
    private String time;
    private boolean available;

    public Timeslot(String supervisorId, String date, String time, boolean available) {
        this.supervisorId = supervisorId;
        this.date = date;
        this.time = time;
        this.available = available;
    }

    // Getters and Setters
    public String getSupervisorId() { return supervisorId; }
    public String getDate() { return date; }
    public String getTime() { return time; }
    public boolean isAvailable() { return available; }

    public void setAvailable(boolean available) { this.available = available; }

    @Override
    public String toString() {
        return supervisorId + "," + date + "," + time + "," + available;
    }
}