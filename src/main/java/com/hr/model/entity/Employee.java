package com.hr.model.entity;

import com.hr.model.enums.Education;
import com.hr.model.enums.EmpStatus;
import com.hr.model.enums.Gender;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 员工实体，对应表 employee。 */
public class Employee {
    private int empNo;
    private String name;
    private Gender gender;
    private LocalDate birthDate;
    private String nativePlace;
    private Education education;
    private String school;
    private String major;
    private String phone;
    private String email;
    private String address;
    private String emergencyContact;
    private String emergencyPhone;
    private String selfIntro;
    private int deptId;
    private String position;
    private String levelCode;
    private LocalDate hireDate;
    private EmpStatus status;
    private boolean infoLocked;
    private LocalDateTime profileSubmittedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Employee() {
    }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public Gender getGender() { return gender; }

    public void setGender(Gender gender) { this.gender = gender; }

    public LocalDate getBirthDate() { return birthDate; }

    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }

    public String getNativePlace() { return nativePlace; }

    public void setNativePlace(String nativePlace) { this.nativePlace = nativePlace; }

    public Education getEducation() { return education; }

    public void setEducation(Education education) { this.education = education; }

    public String getSchool() { return school; }

    public void setSchool(String school) { this.school = school; }

    public String getMajor() { return major; }

    public void setMajor(String major) { this.major = major; }

    public String getPhone() { return phone; }

    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }

    public void setEmail(String email) { this.email = email; }

    public String getAddress() { return address; }

    public void setAddress(String address) { this.address = address; }

    public String getEmergencyContact() { return emergencyContact; }

    public void setEmergencyContact(String emergencyContact) { this.emergencyContact = emergencyContact; }

    public String getEmergencyPhone() { return emergencyPhone; }

    public void setEmergencyPhone(String emergencyPhone) { this.emergencyPhone = emergencyPhone; }

    public String getSelfIntro() { return selfIntro; }

    public void setSelfIntro(String selfIntro) { this.selfIntro = selfIntro; }

    public int getDeptId() { return deptId; }

    public void setDeptId(int deptId) { this.deptId = deptId; }

    public String getPosition() { return position; }

    public void setPosition(String position) { this.position = position; }

    public String getLevelCode() { return levelCode; }

    public void setLevelCode(String levelCode) { this.levelCode = levelCode; }

    public LocalDate getHireDate() { return hireDate; }

    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }

    public EmpStatus getStatus() { return status; }

    public void setStatus(EmpStatus status) { this.status = status; }

    public boolean isInfoLocked() { return infoLocked; }

    public void setInfoLocked(boolean infoLocked) { this.infoLocked = infoLocked; }

    public LocalDateTime getProfileSubmittedAt() { return profileSubmittedAt; }

    public void setProfileSubmittedAt(LocalDateTime profileSubmittedAt) { this.profileSubmittedAt = profileSubmittedAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public boolean isActive() {
        return status == EmpStatus.ACTIVE;
    }
}
