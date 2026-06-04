package models;

public class Appointment {
    private String appointmentId;
    private String studentId;
    private String supervisorId;
    private String date;
    private String time;
    private String status; // "pending", "approved", "rejected", "cancelled"
    private String purpose;
    private String feedback;

    public Appointment(String appointmentId, String studentId, String supervisorId, 
                      String date, String time, String purpose) {
        this.appointmentId = appointmentId;
        this.studentId = studentId;
        this.supervisorId = supervisorId;
        this.date = date;
        this.time = time;
        this.purpose = purpose;
        this.status = "pending";
        this.feedback = "";
    }

    // Getters and Setters
    public String getAppointmentId() { return appointmentId; }
    public String getStudentId() { return studentId; }
    public String getSupervisorId() { return supervisorId; }
    public String getDate() { return date; }
    public String getTime() { return time; }
    public String getStatus() { return status; }
    public String getPurpose() { return purpose; }
    public String getFeedback() { return feedback; }

    public void setStatus(String status) { this.status = status; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
    public void setDate(String date) { this.date = date; }
    public void setTime(String time) { this.time = time; }

    @Override
    public String toString() {
        return appointmentId + "," + studentId + "," + supervisorId + "," + date + "," + 
               time + "," + status + "," + purpose + "," + feedback;
    }
}