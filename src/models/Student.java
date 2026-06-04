package models;

import java.util.ArrayList;
import java.util.List;

public class Student extends User {
    private List<String> supervisorIds; // 改为列表存储多个导师ID
    private String intake;
    private String program;

    public Student(String username, String password, String name, String email, 
                  List<String> supervisorIds, String intake, String program) {
        super(username, password, "student", name, email);
        this.supervisorIds = supervisorIds != null ? supervisorIds : new ArrayList<>();
        this.intake = intake;
        this.program = program;
    }

    // Getters and Setters
    public List<String> getSupervisorIds() { return supervisorIds; }
    public String getIntake() { return intake; }
    public String getProgram() { return program; }

    public void setSupervisorIds(List<String> supervisorIds) { 
        this.supervisorIds = supervisorIds != null ? supervisorIds : new ArrayList<>(); 
    }
    
    public void addSupervisorId(String supervisorId) {
        if (!this.supervisorIds.contains(supervisorId)) {
            this.supervisorIds.add(supervisorId);
        }
    }
    
    public void removeSupervisorId(String supervisorId) {
        this.supervisorIds.remove(supervisorId);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(super.toString()).append(",");
        sb.append(String.join(";", supervisorIds)).append(",");
        sb.append(intake).append(",");
        sb.append(program);
        return sb.toString();
    }
}