package com.enterprise.cms.repository;

import com.enterprise.cms.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmail(String email);
    boolean existsByEmail(String email);
    List<AppUser> findByRole(Role role);
    List<AppUser> findByRoleNot(Role role);
    List<AppUser> findByRoleAndAccountStatus(Role role, AccountStatus status);
}
