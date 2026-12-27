package ru.ilya.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.ilya.auth.entity.Account;
import ru.ilya.auth.repository.AccountRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class AccountCredentials {
    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(30);
    private static final Duration RESEND_DELAY = Duration.ofMinutes(1);
    private final SecureRandom random = new SecureRandom();
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final EmailService mail;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;
    private final String issuer;
    private final boolean verificationRequired;

    public AccountCredentials(AccountRepository accounts, PasswordEncoder passwords, EmailService mail,
                              org.springframework.jdbc.core.JdbcTemplate jdbc,
                              @Value("${spring.security.oauth2.authorizationserver.issuer}") String issuer,
                              @Value("${app.require-verified-email}") boolean verificationRequired) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.mail = mail;
        this.jdbc = jdbc;
        this.issuer = issuer;
        this.verificationRequired = verificationRequired;
    }

    public String encode(String password) {
        if (password == null || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid password length");
        }
        return passwords.encode(password);
    }

    public void requestInitialVerification(Account account) {
        if (!verificationRequired) return;
        if (account.getEmail() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email required");
        }
        sendVerification(account, account.getEmail());
    }

    @Transactional
    public void changeEmail(UUID id, String address) {
        Account account = lockAccount(id);
        if (!verificationRequired) {
            account.setEmail(address);
            account.setEmailVerifiedAt(null);
            return;
        }
        if (address == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email required");
        if (resentTooSoon(account.getEmailTokenExpiresAt())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        }
        sendVerification(account, address);
    }

    private void sendVerification(Account account, String address) {
        String token = newToken();
        account.setEmailTokenHash(hash(token));
        account.setEmailTokenExpiresAt(Instant.now().plus(TOKEN_LIFETIME));
        account.setPendingEmail(address);
        mail.sendEmail("Confirm your Tox account email: " + issuer + "/verify-email#token=" + token, address);
    }

    @Transactional
    public void confirmEmail(String token) {
        Account account = accounts.findAccountByEmailTokenHash(hash(token)).orElseThrow(this::invalidToken);
        if (!active(account.getEmailTokenExpiresAt())) throw invalidToken();
        account.setEmail(account.getPendingEmail());
        account.setEmailVerifiedAt(Instant.now());
        account.setPendingEmail(null);
        account.setEmailTokenHash(null);
        account.setEmailTokenExpiresAt(null);
        clearResetToken(account);
    }

    @Transactional
    public void resendVerification(String address) {
        if (!verificationRequired) return;
        var match = accounts.findAccountByEmail(address);
        if (match.isEmpty()) return;
        Account account = lockAccount(match.get().getId());
        if (!address.equals(account.getEmail()) || account.getEmailVerifiedAt() != null
                || resentTooSoon(account.getEmailTokenExpiresAt())) return;
        sendVerification(account, address);
    }

    @Transactional
    public void requestReset(String address) {
        if (address == null) return;
        var match = accounts.findAccountByEmail(address);
        if (match.isEmpty()) return;
        Account account = lockAccount(match.get().getId());
        if (!address.equals(account.getEmail()) || account.getEmailVerifiedAt() == null
                || resentTooSoon(account.getResetTokenExpiresAt())) return;
        String token = newToken();
        account.setResetTokenHash(hash(token));
        account.setResetTokenExpiresAt(Instant.now().plus(TOKEN_LIFETIME));
        mail.sendEmail("Reset your Tox password: " + issuer + "/reset-password#token=" + token, address);
    }

    @Transactional
    public void resetPassword(String token, String password) {
        Account account = accounts.findAccountByResetTokenHash(hash(token)).orElseThrow(this::invalidToken);
        if (!active(account.getResetTokenExpiresAt())) throw invalidToken();
        account.setPassword(encode(password));
        clearResetToken(account);
        invalidateSessions(account);
    }

    @Transactional
    public void changePassword(UUID id, String currentPassword, String newPassword) {
        Account account = lockAccount(id);
        if (!passwords.matches(currentPassword, account.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Incorrect current password");
        }
        account.setPassword(encode(newPassword));
        clearResetToken(account);
        invalidateSessions(account);
    }

    private void invalidateSessions(Account account) {
        jdbc.update("DELETE FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ?", account.getId().toString());
    }

    private Account lockAccount(UUID id) {
        return accounts.findLockedById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void clearResetToken(Account account) {
        account.setResetTokenHash(null);
        account.setResetTokenExpiresAt(null);
    }

    private boolean active(Instant expiresAt) {
        return expiresAt != null && expiresAt.isAfter(Instant.now());
    }

    private boolean resentTooSoon(Instant previousExpiry) {
        return previousExpiry != null
                && previousExpiry.minus(TOKEN_LIFETIME).plus(RESEND_DELAY).isAfter(Instant.now());
    }

    private ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired link");
    }

    private String newToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
