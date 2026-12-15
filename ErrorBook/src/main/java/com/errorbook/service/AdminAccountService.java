package com.errorbook.service;

import com.errorbook.entity.AdminUser;
import com.errorbook.exception.BadRequestException;
import com.errorbook.exception.ResourceNotFoundException;
import com.errorbook.repository.AdminUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;

/**
 * Creates the first administrator and handles password changes. Passwords are stored as BCrypt hashes only.
 */
@Service
public class AdminAccountService {

    private static final Logger log = LoggerFactory.getLogger(AdminAccountService.class);
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AdminUserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final String configuredUsername;
    private final String configuredPassword;
    private final Path credentialsFile;

    public AdminAccountService(AdminUserRepository repository,
                               PasswordEncoder passwordEncoder,
                               @Value("${errorbook.admin.username:admin}") String configuredUsername,
                               @Value("${errorbook.admin.password:}") String configuredPassword,
                               @Value("${errorbook.db.path:data/errorbook.db}") String dbPath) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.configuredUsername = configuredUsername == null || configuredUsername.isBlank() ? "admin" : configuredUsername.trim();
        this.configuredPassword = configuredPassword == null ? "" : configuredPassword;
        Path dbFile = Path.of(dbPath).toAbsolutePath().normalize();
        Path folder = dbFile.getParent() != null ? dbFile.getParent() : Path.of(".").toAbsolutePath();
        this.credentialsFile = folder.resolve("admin-credentials.txt");
    }

    /** Creates the administrator only when none exists yet (never changes an existing account). */
    @Transactional
    public void ensureInitialAdmin() {
        if (repository.count() > 0) {
            return;
        }
        boolean generated = configuredPassword.isEmpty();
        String password = generated ? generatePassword(14) : configuredPassword;
        if (!generated && password.length() < 8) {
            throw new IllegalStateException("ERRORBOOK_ADMIN_PASSWORD must be at least 8 characters long.");
        }
        AdminUser admin = new AdminUser();
        admin.setUsername(configuredUsername);
        admin.setPasswordHash(passwordEncoder.encode(password));
        repository.save(admin);

        if (generated) {
            writeCredentialsFile(configuredUsername, password);
            log.warn("""

                    ==================================================================
                      FIRST RUN - ADMIN ACCOUNT CREATED
                        Username : {}
                        Password : {}
                      Saved in : {}
                      Sign in at http://localhost:8080/login.html and change the
                      password from the admin panel (Account button).
                    ==================================================================
                    """, configuredUsername, password, credentialsFile);
        } else {
            log.info("Admin account '{}' created from the configured environment variables.", configuredUsername);
        }
    }

    @Transactional
    public void changePassword(String username, String currentPassword, String newPassword) {
        AdminUser admin = repository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("Administrator account not found."));
        if (!passwordEncoder.matches(currentPassword, admin.getPasswordHash())) {
            throw new BadRequestException("The current password is not correct.");
        }
        if (passwordEncoder.matches(newPassword, admin.getPasswordHash())) {
            throw new BadRequestException("The new password must be different from the current one.");
        }
        admin.setPasswordHash(passwordEncoder.encode(newPassword));
        repository.save(admin);
        try {
            Files.deleteIfExists(credentialsFile);
        } catch (IOException e) {
            log.warn("Could not delete {}: {}", credentialsFile, e.getMessage());
        }
        log.info("Password changed for admin '{}'.", admin.getUsername());
    }

    static String generatePassword(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    private void writeCredentialsFile(String username, String password) {
        try {
            Files.createDirectories(credentialsFile.getParent());
            Files.writeString(credentialsFile, "ErrorBook first-run admin login" + System.lineSeparator()
                    + "Username: " + username + System.lineSeparator()
                    + "Password: " + password + System.lineSeparator()
                    + "(This file is deleted automatically when you change the password in the admin panel.)"
                    + System.lineSeparator());
        } catch (IOException e) {
            log.warn("Could not write {}: {}", credentialsFile, e.getMessage());
        }
    }
}
