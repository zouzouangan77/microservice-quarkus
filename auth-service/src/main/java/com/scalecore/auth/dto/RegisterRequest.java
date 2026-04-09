package com.scalecore.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// RegisterRequest.java — DTO pour l'inscription d'un nouvel utilisateur
public class RegisterRequest {
    @NotBlank @Email
    public String email;

    @NotBlank @Size(min = 8, message = "Mot de passe : 8 caractères minimum")
    public String password;

    @NotBlank
    public String name;
}