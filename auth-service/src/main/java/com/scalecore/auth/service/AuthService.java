package com.scalecore.auth.service;


import com.scalecore.auth.dto.LoginRequest;
import com.scalecore.auth.dto.RegisterRequest;
import com.scalecore.auth.dto.TokenResponse;
import com.scalecore.auth.entity.User;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@ApplicationScoped
public class AuthService {

    // Durée de validité du token : 1 heure
    private static final long TOKEN_DURATION_SEC = 3600;

    @ConfigProperty(name = "mp.jwt.verify.issuer")
    String issuer;

    @Transactional
    public User register(RegisterRequest req) {
        // Vérifier l'unicité de l'email
        if (User.findByEmail(req.email).isPresent()) {
            throw new WebApplicationException(
                Response.status(409)
                    .entity(Map.of("error", "Email déjà utilisé"))
                    .build()
            );
        }

        User user = new User();
        user.email    = req.email.toLowerCase().trim();
        user.name     = req.name.trim();
        // Bcrypt avec facteur de coût 12 (bon équilibre sécurité/perf)
        user.passwordHash = BcryptUtil.bcryptHash(req.password, 12);
        user.role     = User.Role.USER;
        user.persist();

        return user;
    }

    public TokenResponse login(LoginRequest req) {
        User user = User.findByEmail(req.email.toLowerCase())
            .orElseThrow(() -> new WebApplicationException(
                Response.status(401)
                    .entity(Map.of("error", "Identifiants invalides"))
                    .build()
            ));

        if (!user.active) {
            throw new WebApplicationException(
                Response.status(403)
                    .entity(Map.of("error", "Compte désactivé"))
                    .build()
            );
        }

        // Vérifier le mot de passe contre le hash Bcrypt
        if (!BcryptUtil.matches(req.password, user.passwordHash)) {
            throw new WebApplicationException(
                Response.status(401)
                    .entity(Map.of("error", "Identifiants invalides"))
                    .build()
            );
        }

        String token = generateToken(user);

        return new TokenResponse(
            token,
            "Bearer",
            TOKEN_DURATION_SEC,
            user.id.toString(),
            user.role.name()
        );
    }

    private String generateToken(User user) {
        return Jwt.issuer(issuer)
            .subject(user.id.toString())
            // groups = rôles utilisés par @RolesAllowed dans les services
            .groups(Set.of(user.role.name()))
            // claims custom pour les services downstream
            .claim("email", user.email)
            .claim("name",  user.name)
            // jti unique pour prévenir la réutilisation (si blacklist)
            .claim("jti", UUID.randomUUID().toString())
            .expiresIn(Duration.ofSeconds(TOKEN_DURATION_SEC))
            .sign(); // signe avec privateKey.pem (chargé auto par Quarkus)
    }
}