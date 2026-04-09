package com.scalecore.user.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;

@Entity
@Table(name = "users")
@EntityListeners(AuditingEntityListener.class)
public class User extends PanacheEntityBase {

    @Id
    @GeneratedValue
    public UUID id;

    @Column(unique = true, nullable = false)
    public String email;

    @Column(nullable = false)
    public String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public Role role = Role.USER;

    @Column(nullable = false)
    public boolean active = true;

    @Column(updatable = false)
    public Instant createdAt = Instant.now();

    public Instant updatedAt = Instant.now();

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    public UserProfile profile;

    // ---- Finders statiques (style Panache actif) ----

    public static Optional<User> findByEmail(String email) {
        return find("lower(email)", email.toLowerCase()).firstResultOptional();
    }

    public static PanacheQuery<User> findAllActive() {
        return find("active = true ORDER BY createdAt DESC");
    }

    public static PanacheQuery<User> findByRole(Role role) {
        return find("role = ?1 AND active = true", role);
    }

    public static long countActive() {
        return count("active", true);
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public enum Role { USER, ADMIN, MODERATOR }
}
