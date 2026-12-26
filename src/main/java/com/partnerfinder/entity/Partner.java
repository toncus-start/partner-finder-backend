package com.partnerfinder.entity;

import java.time.LocalDateTime;

/**
 * A row of the "partners" table, mapped manually with JdbcTemplate
 * (no JPA/Hibernate involved — see PartnerRepository).
 */
public class Partner {

    private Integer privateNo;
    private String name;
    private String gender;
    private String uid;
    private String email;
    private String country;
    private String state;
    private String androidId;
    private LocalDateTime nextBillingDate;
    private Integer age;
    private String interests;
    private String searchNames;
    private String photoUrl;

    public Partner() {
    }

    /** Kept so any existing 3-arg caller still compiles. */
    public Partner(Integer privateNo, String name, String gender) {
        this.privateNo = privateNo;
        this.name = name;
        this.gender = gender;
    }

    public Partner(Integer privateNo,
                   String name,
                   String gender,
                   String uid,
                   String email,
                   String country,
                   String state,
                   String androidId,
                   LocalDateTime nextBillingDate) {
        this.privateNo = privateNo;
        this.name = name;
        this.gender = gender;
        this.uid = uid;
        this.email = email;
        this.country = country;
        this.state = state;
        this.androidId = androidId;
        this.nextBillingDate = nextBillingDate;
    }

    public Integer getPrivateNo() {
        return privateNo;
    }

    public void setPrivateNo(Integer privateNo) {
        this.privateNo = privateNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getAndroidId() {
        return androidId;
    }

    public void setAndroidId(String androidId) {
        this.androidId = androidId;
    }

    public LocalDateTime getNextBillingDate() {
        return nextBillingDate;
    }

    public void setNextBillingDate(LocalDateTime nextBillingDate) {
        this.nextBillingDate = nextBillingDate;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public String getInterests() {
        return interests;
    }

    public void setInterests(String interests) {
        this.interests = interests;
    }

    public String getSearchNames() {
        return searchNames;
    }

    public void setSearchNames(String searchNames) {
        this.searchNames = searchNames;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    @Override
    public String toString() {
        return "Partner{privateNo=" + privateNo
                + ", name='" + name + '\''
                + ", gender='" + gender + '\''
                + ", uid='" + uid + '\''
                + ", country='" + country + '\''
                + ", state='" + state + '\''
                + '}';
    }
}