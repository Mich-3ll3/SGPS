package mx.uv.sgps.model.pojo;

/**
 *
 * @author m1ch3
 */
public class AdministrativeStaff {
    
    private int userId;
    private String personnelNumber;
    private User user;

    public AdministrativeStaff() {
        
    }

    public AdministrativeStaff(int userId, String personnelNumber) {
        this.userId = userId;
        this.personnelNumber = personnelNumber;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getPersonnelNumber() {
        return personnelNumber;
    }

    public void setPersonnelNumber(String personnelNumber) {
        this.personnelNumber = personnelNumber;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

}
