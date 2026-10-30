package com.voyagecraft.auth;

import com.voyagecraft.auth.model.AppUser;
import com.voyagecraft.auth.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
public class AuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Demo accounts so the system can be tried right after start-up. */
    @Bean
    CommandLineRunner seedUsers(UserRepository users, PasswordEncoder encoder) {
        return args -> {
            if (!users.existsByUsername("admin")) {
                users.save(new AppUser("admin", encoder.encode("admin123"), "VoyageCraft Admin",
                        "admin@voyagecraft.com", "ADMIN"));
            }
            if (!users.existsByUsername("traveler")) {
                users.save(new AppUser("traveler", encoder.encode("traveler123"), "Demo Traveler",
                        "traveler@voyagecraft.com", "TRAVELER"));
            }
        };
    }
}
