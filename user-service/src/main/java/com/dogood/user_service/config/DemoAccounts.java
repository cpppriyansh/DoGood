package com.dogood.user_service.config;

import com.dogood.user_service.entities.User;
import com.dogood.user_service.enums.Role;
import com.dogood.user_service.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("local & demo")
public class DemoAccounts implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String representativePassword;
    private final String adminPassword;

    public DemoAccounts(UserRepository users, PasswordEncoder encoder,
                        @Value("${demo.representative.password}") String representativePassword,
                        @Value("${demo.admin.password}") String adminPassword) {
        this.users = users;
        this.encoder = encoder;
        this.representativePassword = representativePassword;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        provision("Demo Representative", "representative@dogood.example", Role.NGO_REPRESENTATIVE, representativePassword);
        provision("Demo Admin", "admin@dogood.example", Role.ADMIN, adminPassword);
    }

    private void provision(String name, String email, Role role, String password) {
        if (password.isBlank() || password.length() < 12 || password.length() > 128) {
            throw new IllegalStateException("Use a demo password of 12 to 128 characters");
        }
        var existing = users.findByEmail(email);
        if (existing.isPresent()) {
            if (existing.get().getRole() != role || !encoder.matches(password, existing.get().getPasswordHash())) {
                throw new IllegalStateException("Demo account conflict for " + email);
            }
            return;
        }
        users.save(User.createAccount(name, email, encoder.encode(password), null, role));
    }
}
