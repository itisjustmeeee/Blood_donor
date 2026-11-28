package ru.mirea.blood.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.mirea.blood.domain.AppUser;
import ru.mirea.blood.repository.UserRepository;

import java.util.List;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedUsers(UserRepository users, PasswordEncoder encoder) {
        return args -> {
            for (String email : List.of(
                    "test.multi@example.com",
                    "test.examination@example.com",
                    "test.accepted@example.com",
                    "test.rejected@example.com",
                    "test.doctor@example.com",
                    "ivanov@example.com",
                    "petrova@example.com",
                    "doctor@example.com")) {
                users.findByUsername(email).ifPresent(user -> {
                    user.setPasswordHash(encoder.encode("password"));
                    user.setTemporaryPassword(false);
                    user.setFailedAttempts(0);
                    user.setLockedUntil(null);
                    user.setActive(true);
                    users.save(user);
                });
            }
        };
    }
}
