package com.scalecore.auth.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Optional;



@Entity
@Table(name = "users")
public class User extends PanacheEntity {

    @Column(unique = true, nullable = false)
    public String email;

    @Column(nullable = false)
    public String passwordHash;

    @Column(nullable = false)
    public String name;

    @Enumerated(EnumType.STRING)
    public Role role = Role.USER;

    @Column(nullable = false)
    public boolean active = true;

    @Column(updatable = false)
    public Instant createdAt = Instant.now();

    // Finder statique Panache
    public static Optional<User> findByEmail(String email) {
        return find("email", email).firstResultOptional();
    }

    public enum Role { USER, ADMIN }
}