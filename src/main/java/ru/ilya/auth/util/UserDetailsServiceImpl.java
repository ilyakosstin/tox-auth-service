package ru.ilya.auth.util;

import org.springframework.beans.factory.annotation.Value;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import ru.ilya.auth.repository.AccountRepository;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final AccountRepository accountRepository;

    @Value("${app.require-verified-email}")
    private boolean requireVerifiedEmail;

    public UserDetailsServiceImpl(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Override
    @NullMarked
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return accountRepository.findAccountByUsername(username)
                .map(account -> new UserDetailsImpl(account.getId(), account.getPassword(),
                        !"!".equals(account.getPassword())
                                && (!requireVerifiedEmail || account.getEmailVerifiedAt() != null)))
                .orElseThrow(() -> new UsernameNotFoundException("Account with username='" + username +"' was not found"));
    }
}
