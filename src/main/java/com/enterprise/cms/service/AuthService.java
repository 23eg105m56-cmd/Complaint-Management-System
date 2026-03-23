package com.enterprise.cms.service;

import com.enterprise.cms.dto.LoginRequest;
import com.enterprise.cms.dto.RegisterRequest;
import com.enterprise.cms.entity.AppUser;
import com.enterprise.cms.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authManager;
    private final JwtUtil jwtUtil;
    private final UserService userService;

    public String login(LoginRequest req) {
        var auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getEmail(), req.getPassword()));
        userService.updateLastLogin(req.getEmail());
        return jwtUtil.generate((UserDetails) auth.getPrincipal());
    }

    public AppUser registerUser (RegisterRequest r) { return userService.registerUser(r); }
    public AppUser registerStaff(RegisterRequest r) { return userService.registerStaff(r); }

    public String redirect(String email) {
        return userService.findByEmail(email).map(u -> switch (u.getRole()) {
            case ADMIN -> "/admin/dashboard";
            case STAFF -> "/staff/dashboard";
            case USER  -> "/user/dashboard";
        }).orElse("/auth/login");
    }
}
