package mx.uv.sgps.model.pojo;

/**
 *
 * @author brian
 */
public class EducationalExperience {

    private int id;
    private String code;
    private String name;
    private String description;
    private SubjectStatus status;

    public EducationalExperience() {
    }

    public EducationalExperience(String code, String name, SubjectStatus status) {
        this.code = code;
        this.name = name;
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public SubjectStatus getStatus() {
        return status;
    }

    public void setStatus(SubjectStatus status) {
        this.status = status;
    }

}
