package ru.ilya.auth.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ru.ilya.auth.controller.dto.RegisterRequest;
import ru.ilya.auth.entity.dto.AccountPrivateDto;
import ru.ilya.auth.service.AccountService;

@RestController
public class RegisterController {

    private final AccountService accountService;
    private final boolean requireVerifiedEmail;

    public RegisterController(AccountService accountService,
                              @Value("${app.require-verified-email}") boolean requireVerifiedEmail) {
        this.accountService = accountService;
        this.requireVerifiedEmail = requireVerifiedEmail;
    }

    @PostMapping("/api/register")
    public ResponseEntity<AccountPrivateDto> register(
            @RequestBody @Valid RegisterRequest request
    ) {
        AccountPrivateDto dto = accountService.createAccount(request);
        return requireVerifiedEmail ? ResponseEntity.accepted().body(dto) : ResponseEntity.ok(dto);
    }

}
