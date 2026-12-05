package com.hr.model.dto;

import com.hr.model.enums.Education;
import com.hr.model.enums.Gender;
import java.time.LocalDate;

/** 员工档案填写表单。 */
public class ProfileForm {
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

    public ProfileForm() {
    }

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
}
