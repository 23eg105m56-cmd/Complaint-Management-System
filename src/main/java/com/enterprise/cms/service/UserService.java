package com.enterprise.cms.service;

import com.enterprise.cms.dto.RegisterRequest;
import com.enterprise.cms.entity.*;
import com.enterprise.cms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository repo;
    private final PasswordEncoder encoder;

    public AppUser registerUser(RegisterRequest r) {
        if (repo.existsByEmail(r.getEmail())) throw new RuntimeException("Email already registered");
        return repo.save(AppUser.builder()
                .name(r.getName()).email(r.getEmail())
                .password(encoder.encode(r.getPassword()))
                .role(Role.USER).accountStatus(AccountStatus.ACTIVE)
                .createdAt(LocalDateTime.now()).build());
    }

    public AppUser registerStaff(RegisterRequest r) {
        if (repo.existsByEmail(r.getEmail())) throw new RuntimeException("Email already registered");
        return repo.save(AppUser.builder()
                .name(r.getName()).email(r.getEmail())
                .password(encoder.encode(r.getPassword()))
                .role(Role.STAFF).accountStatus(AccountStatus.PENDING_APPROVAL)
                .createdAt(LocalDateTime.now()).build());
    }

    public Optional<AppUser> findByEmail(String e) { return repo.findByEmail(e); }
    public Optional<AppUser> findById(Long id)      { return repo.findById(id); }
    public List<AppUser> findAll()                  { return repo.findAll(); }
    public List<AppUser> findByRole(Role r)         { return repo.findByRole(r); }
    public List<AppUser> findNonAdmins()            { return repo.findByRoleNot(Role.ADMIN); }

    public List<AppUser> findPendingStaff() {
        return repo.findByRoleAndAccountStatus(Role.STAFF, AccountStatus.PENDING_APPROVAL);
    }

    @Transactional
    public AppUser approveStaff(Long id) {
        AppUser u = repo.findById(id).orElseThrow();
        u.setAccountStatus(AccountStatus.ACTIVE);
        return repo.save(u);
    }

    @Transactional
    public void blockUser(Long id) {
        AppUser u = repo.findById(id).orElseThrow();
        if (u.isAdminProtected()) throw new RuntimeException("Cannot block admin");
        u.setAccountStatus(AccountStatus.BLOCKED);
        repo.save(u);
    }

    @Transactional
    public void unblockUser(Long id) {
        AppUser u = repo.findById(id).orElseThrow();
        u.setAccountStatus(AccountStatus.ACTIVE);
        repo.save(u);
    }

    @Transactional
    public AppUser changeRole(Long id, Role role) {
        AppUser u = repo.findById(id).orElseThrow();
        if (u.isAdminProtected()) throw new RuntimeException("Cannot modify admin");
        u.setRole(role);
        if (role == Role.STAFF) u.setAccountStatus(AccountStatus.ACTIVE);
        return repo.save(u);
    }

    @Transactional
    public void updateLastLogin(String email) {
        repo.findByEmail(email).ifPresent(u -> { u.setLastLogin(LocalDateTime.now()); repo.save(u); });
    }
}
