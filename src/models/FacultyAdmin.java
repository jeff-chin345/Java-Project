package models;

public class FacultyAdmin extends User {
    public FacultyAdmin(String username, String password, String name, String email) {
        super(username, password, "faculty_admin", name, email);
    }
}