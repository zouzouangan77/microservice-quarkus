package com.scalecore.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;


// LoginRequest.java —  DTO de connexion
public class LoginRequest {
    @NotBlank @Email
    public String email;

    @NotBlank
    public String password;
}