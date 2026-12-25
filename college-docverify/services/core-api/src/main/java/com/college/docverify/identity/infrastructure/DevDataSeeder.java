package com.college.docverify.identity.infrastructure;

import com.college.docverify.common.security.Role;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates one staff account per role on a developer's machine. Never runs outside the "dev" profile. */
@Component
@Profile("dev")
class DevDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String seedPassword;

    DevDataSeeder(UserRepository users, PasswordEncoder passwordEncoder, Clock clock,
            @Value("${docverify.dev.seed-password:}") String seedPassword) {
        if (seedPassword == null || seedPassword.isBlank()) {
            throw new IllegalStateException("docverify.dev.seed-password (env SEED_PASSWORD) must be set in dev; "
                    + "run `bash infra/gen-secrets.sh` and load infra/.env");
        }
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.seedPassword = seedPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        seed("Dev Admin", "admin@college.test", Role.ADMIN);
        seed("Dev Verifier", "verifier@college.test", Role.VERIFIER);
        seed("Dev Admission Officer", "officer@college.test", Role.ADMISSION_OFFICER);
        seed("Dev Auditor", "auditor@college.test", Role.AUDITOR);
    }

    private void seed(String name, String email, Role role) {
        if (users.findByEmail(email).isEmpty()) {
            users.save(User.staff(name, email, role, passwordEncoder.encode(seedPassword), clock.instant()));
            log.info("Seeded dev staff account {} ({})", email, role);
        }
    }
}
