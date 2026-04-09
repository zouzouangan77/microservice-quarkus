package com.scalecore.user.dto;

import jakarta.validation.constraints.Size;

// UpdateUserRequest.java — entrée
public class UpdateUserRequest {
    @Size(min = 2, max = 100)
    public String name;

    @Size(max = 500)
    public String bio;

    public String phone;
    public String avatarUrl;
    public String timezone;
}