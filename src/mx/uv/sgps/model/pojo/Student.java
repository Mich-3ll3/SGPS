package mx.uv.sgps.model.pojo;

/**
 *
 * @author m1ch3
 */

public class Student {
    
    private int userId;
    private String enrollmentNumber;
    private String educationalInstitution;
    private User user;

    public Student() {
    }

    public Student(int userId, String enrollmentNumber,
            String educationalInstitution) {
        this.userId = userId;
        this.enrollmentNumber = enrollmentNumber;
        this.educationalInstitution = educationalInstitution;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getEnrollmentNumber() {
        return enrollmentNumber;
    }

    public void setEnrollmentNumber(String enrollmentNumber) {
        this.enrollmentNumber = enrollmentNumber;
    }

    public String getEducationalInstitution() {
        return educationalInstitution;
    }

    public void setEducationalInstitution(String educationalInstitution) {
        this.educationalInstitution = educationalInstitution;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }
    
    
}
