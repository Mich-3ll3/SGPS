package mx.uv.sgps.model.pojo;

/**
 *
 * @author m1ch3
 */

public class Area {
    
    private int id;
    private String code;
    private String name;
    private String description;
    private int capacity;
    private RecordStatus status;

    public Area() {
    }

    public Area(String code, String name, String description) {
        this.code = code;
        this.name = name;
        this.description = description;
        this.status = RecordStatus.ACTIVO;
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

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public RecordStatus getStatus() {
        return status;
    }

    public void setStatus(RecordStatus status) {
        this.status = status;
    }
    
    
}
