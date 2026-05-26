package com.dto;

public class UserProfileUpdateRequest {
    private String username;
    private String password;

    public UserProfileUpdateRequest() {}

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
