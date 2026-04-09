package com.scalecore.user.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scalecore.user.entity.User;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;

@ApplicationScoped
public class UserSeedService {

    private static final Logger LOG = Logger.getLogger(UserSeedService.class);

    @ConfigProperty(name = "app.seed.users.enabled", defaultValue = "true")
    boolean enabled;

    @ConfigProperty(name = "app.seed.users.file", defaultValue = "seed/users.json")
    String seedFile;

    @Inject
    ObjectMapper objectMapper;

    void onStart(@Observes StartupEvent ignored) {
        if (!enabled) {
            LOG.info("User-service users seed disabled");
            return;
        }
        seedUsers();
    }

    @Transactional
    void seedUsers() {
        try (InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(seedFile)) {
            if (in == null) {
                LOG.warnf("User-service seed file not found on classpath: %s", seedFile);
                return;
            }

            SeedUsersFile payload = objectMapper.readValue(in, SeedUsersFile.class);
            List<SeedUser> users = payload == null || payload.users == null ? List.of() : payload.users;

            int created = 0;
            for (SeedUser candidate : users) {
                if (candidate == null || isBlank(candidate.email) || isBlank(candidate.name)) {
                    continue;
                }

                String email = candidate.email.trim().toLowerCase(Locale.ROOT);
                if (User.findByEmail(email).isPresent()) {
                    continue;
                }

                User user = new User();
                user.email = email;
                user.name = candidate.name.trim();
                user.role = parseRole(candidate.role);
                user.active = candidate.active == null || candidate.active;
                user.persist();
                created++;
            }

            LOG.infof("User-service seed completed: created=%d", created);
        } catch (IOException e) {
            LOG.errorf(e, "Unable to seed user-service users from %s", seedFile);
        }
    }

    private User.Role parseRole(String rawRole) {
        if (isBlank(rawRole)) {
            return User.Role.USER;
        }
        try {
            return User.Role.valueOf(rawRole.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            LOG.warnf("Unknown role '%s' in user-service seed; fallback USER", rawRole);
            return User.Role.USER;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static class SeedUsersFile {
        public List<SeedUser> users;
    }

    public static class SeedUser {
        public String email;
        public String name;
        public String role;
        public Boolean active;
    }
}
