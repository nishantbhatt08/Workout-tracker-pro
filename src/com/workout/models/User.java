package com.workout.models;

public class User {
    public String username;
    public String passwordHash;
    public String email;
    public String phoneNumber;
    public boolean isVerified;
    public String verificationCode;
    public long codeExpiry;
    public long createdAt;
    
    // For password reset
    public String resetCode;
    public long resetCodeExpiry;
    
    public User() {
        this.createdAt = System.currentTimeMillis();
        this.isVerified = false;
    }
    
    public User(String username, String passwordHash, String email) {
        this();
        this.username = username;
        this.passwordHash = passwordHash;
        this.email = email;
    }
}