package com.enterprise.cms.security;

import com.enterprise.cms.entity.AccountStatus;
import com.enterprise.cms.entity.AppUser;
import com.enterprise.cms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        AppUser user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));

        if (user.getAccountStatus() == AccountStatus.PENDING_APPROVAL)
            throw new UsernameNotFoundException("PENDING_APPROVAL");
        if (user.getAccountStatus() == AccountStatus.BLOCKED)
            throw new UsernameNotFoundException("BLOCKED");

        return User.builder()
                .username(user.getEmail())
                .password(user.getPassword())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())))
                .build();
    }
}
