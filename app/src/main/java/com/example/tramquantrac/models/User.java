package com.example.tramquantrac.models;

public class User {
    public String uid;
    public String email;
    public String fullName;
    public String role; // "admin" hoặc "member"

    public User() {
        // Firebase yêu cầu constructor rỗng
    }

    public User(String uid, String email, String fullName, String role) {
        this.uid = uid;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
    }
}