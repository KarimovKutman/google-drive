package dev.kutman.google_drivve;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class GoogleDriveApplication {
    public static void main(String[] args) {
        SpringApplication.run(GoogleDriveApplication.class, args);
    }
}