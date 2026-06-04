package models;

public class Supervisor extends User {
    private String department;
    private String subject; // 新增科目字段

    public Supervisor(String username, String password, String name, String email, 
                     String department, String subject) {
        super(username, password, "supervisor", name, email);
        this.department = department;
        this.subject = subject;
    }

    public String getDepartment() { return department; }
    public String getSubject() { return subject; } // 新增getter

    public void setDepartment(String department) { this.department = department; }
    public void setSubject(String subject) { this.subject = subject; } // 新增setter

    @Override
    public String toString() {
        return super.toString() + "," + department + "," + subject;
    }
}