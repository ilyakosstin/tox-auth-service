package ru.ilya.auth.service;

import jakarta.transaction.Transactional;
import jakarta.validation.constraints.NotBlank;
import lombok.extern.log4j.Log4j2;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import ru.ilya.auth.controller.dto.RegisterRequest;
import ru.ilya.auth.entity.Account;
import ru.ilya.auth.entity.dto.AccountMapper;
import ru.ilya.auth.entity.dto.AccountPrivateDto;
import ru.ilya.auth.exceptions.AccountAlreadyExistsException;
import ru.ilya.auth.repository.AccountRepository;
import ru.ilya.auth.util.validation.AccountEmail;
import ru.ilya.auth.util.validation.AccountProfileName;

import java.util.List;
import java.util.UUID;

@Log4j2
@Service
@Validated
public class AccountService {

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccountCredentials credentials;

    public AccountService(AccountRepository accountRepository, PasswordEncoder passwordEncoder, AccountCredentials credentials) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.credentials = credentials;
    }

    private boolean isFaultyEmail(DataIntegrityViolationException e) {
        return e.getMessage().contains(Account.UNIQUE_EMAIL_CONSTRAINT_NAME);
    }

    private boolean isFaultyUsername(DataIntegrityViolationException e) {
        return e.getMessage().contains(Account.UNIQUE_USERNAME_CONSTRAINT_NAME);
    }

    public void setUsername(UUID accountId, @ru.ilya.auth.util.validation.AccountUsername String username) {
        Account account = accountRepository.getAccountById(accountId);
        account.setUsername(username);
        try {
            accountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException e) {
            if (isFaultyUsername(e)) throw new AccountAlreadyExistsException("Username is already in use");
            throw e;
        }
    }

    public void setEmail(UUID accountId, @AccountEmail String email) {
        credentials.changeEmail(accountId, email);
    }

    public void setProfileName(UUID accountId, @AccountProfileName String profileName) {
        Account account = accountRepository.getAccountById(accountId);
        account.setProfileName(profileName);
        accountRepository.save(account);
    }

    @Transactional
    public AccountPrivateDto createAccount(RegisterRequest request) {
        Account account = Account
                .builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .profileName(request.getProfileName())
                .password(credentials.encode(request.getPassword()))
                .build();

        try {
            Account created = accountRepository.saveAndFlush(account);
            credentials.requestInitialVerification(created);
            return AccountMapper.toPrivate(created);
        } catch(DataIntegrityViolationException e) {


            if (isFaultyUsername(e)) {
                throw new AccountAlreadyExistsException("Username is already in use");
            }

            if (isFaultyEmail(e)) {
                throw new AccountAlreadyExistsException("Email is already in use");
            }

            throw new RuntimeException("Unknown error", e);
        }
    }
}


