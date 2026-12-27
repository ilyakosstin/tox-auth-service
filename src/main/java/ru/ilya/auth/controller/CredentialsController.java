package ru.ilya.auth.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.ilya.auth.service.AccountCredentials;
import ru.ilya.auth.util.ToxUser;

@RestController
public class CredentialsController {
    private final AccountCredentials credentials;

    public CredentialsController(AccountCredentials credentials) {
        this.credentials = credentials;
    }

    public record EmailRequest(@NotBlank @Email @Size(max = 512) String email) { }
    public record EmailConfirmation(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String token) { }
    public record PasswordReset(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String token,
                                @NotBlank @Size(min = 8, max = 72) String password) { }
    public record PasswordChange(@NotBlank @Size(max = 72) String currentPassword,
                                 @NotBlank @Size(min = 8, max = 72) String password) { }

    @PostMapping("/api/email/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirm(@Valid @RequestBody EmailConfirmation request) {
        credentials.confirmEmail(request.token());
    }

    @PostMapping("/api/email/confirm/request")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resend(@Valid @RequestBody EmailRequest request) {
        credentials.resendVerification(request.email());
    }

    @PostMapping("/api/password/reset/request")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void requestReset(@Valid @RequestBody EmailRequest request) {
        credentials.requestReset(request.email());
    }

    @PostMapping("/api/password/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@Valid @RequestBody PasswordReset request) {
        credentials.resetPassword(request.token(), request.password());
    }

    @PostMapping("/api/password/change")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void change(ToxUser user, HttpServletRequest servletRequest,
                       @Valid @RequestBody PasswordChange request) {
        credentials.changePassword(user.getUserId(), request.currentPassword(), request.password());
        servletRequest.getSession(false).invalidate();
    }
}
