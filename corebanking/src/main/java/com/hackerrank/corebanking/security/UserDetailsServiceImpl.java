package com.hackerrank.corebanking.security;

import com.hackerrank.corebanking.repository.AccountRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {
    private final AccountRepository accounts;

    public UserDetailsServiceImpl(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return accounts.findByEmailAddressIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("Account not found."));
    }
}
