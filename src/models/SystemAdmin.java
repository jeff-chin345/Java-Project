package models;

public class SystemAdmin extends User {
    private String department;
    private String phone;

    public SystemAdmin(String username, String password, String name, String email, 
                      String department, String phone) {
        super(username, password, "system_admin", name, email);
        this.department = department;
        this.phone = phone;
    }

    public String getDepartment() { return department; }
    public String getPhone() { return phone; }

    public void setDepartment(String department) { this.department = department; }
    public void setPhone(String phone) { this.phone = phone; }

    @Override
    public String toString() {
        return super.toString() + "," + department + "," + phone;
    }
}