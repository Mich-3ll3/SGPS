package mx.uv.sgps.model.pojo;

import java.math.BigDecimal;

/**
 *
 * @author m1ch3
 */

public class CertificateReviewDetails {
    
    private Certificate certificate;
    private int studentId;
    private String enrollmentNumber;
    private String studentName;
    private String courseName;
    private String nrc;
    private String areaName;
    private String enrollmentStatus;
    private BigDecimal grade;
    private BigDecimal attendancePercentage;
    private BigDecimal fulfilledHours;

    public CertificateReviewDetails() {
    }
    
    public void setCertificate(Certificate certificate) {
        this.certificate = certificate;
    }

    public Certificate getCertificate() {
        return certificate;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public String getEnrollmentNumber() {
        return enrollmentNumber;
    }

    public void setEnrollmentNumber(String enrollmentNumber) {
        this.enrollmentNumber = enrollmentNumber;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getNrc() {
        return nrc;
    }

    public void setNrc(String nrc) {
        this.nrc = nrc;
    }

    public String getAreaName() {
        return areaName;
    }

    public void setAreaName(String areaName) {
        this.areaName = areaName;
    }

    public String getEnrollmentStatus() {
        return enrollmentStatus;
    }

    public void setEnrollmentStatus(String enrollmentStatus) {
        this.enrollmentStatus = enrollmentStatus;
    }

    public BigDecimal getGrade() {
        return grade;
    }

    public void setGrade(BigDecimal grade) {
        this.grade = grade;
    }

    public BigDecimal getAttendancePercentage() {
        return attendancePercentage;
    }

    public void setAttendancePercentage(BigDecimal attendancePercentage) {
        this.attendancePercentage = attendancePercentage;
    }

    public BigDecimal getFulfilledHours() {
        return fulfilledHours;
    }

    public void setFulfilledHours(BigDecimal fulfilledHours) {
        this.fulfilledHours = fulfilledHours;
    } 
    
}
