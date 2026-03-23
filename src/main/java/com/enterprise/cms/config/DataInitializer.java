package com.enterprise.cms.config;

import com.enterprise.cms.entity.*;
import com.enterprise.cms.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Random;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepo;
    private final ComplaintRepository complaintRepo;
    private final NotificationRepository notifRepo;
    private final PasswordEncoder encoder;

    @Value("${app.admin.email}")   private String adminEmail;
    @Value("${app.admin.password}") private String adminPassword;
    @Value("${app.admin.name}")    private String adminName;

    @Override
    public void run(String... args) {

        // ── Admin ─────────────────────────────────────────────────────────────
        if (!userRepo.existsByEmail(adminEmail)) {
            userRepo.save(AppUser.builder()
                    .name(adminName).email(adminEmail)
                    .password(encoder.encode(adminPassword))
                    .role(Role.ADMIN).accountStatus(AccountStatus.ACTIVE)
                    .adminProtected(true).createdAt(LocalDateTime.now()).build());
            log.info("✅ Admin created: {}", adminEmail);
        }

        // ── Demo staff ────────────────────────────────────────────────────────
        if (!userRepo.existsByEmail("staff@enterprise.com")) {
            userRepo.save(AppUser.builder()
                    .name("Alex Rivera").email("staff@enterprise.com")
                    .password(encoder.encode("staff123"))
                    .role(Role.STAFF).accountStatus(AccountStatus.ACTIVE)
                    .createdAt(LocalDateTime.now()).build());
        }

        // ── Demo user + sample complaints ─────────────────────────────────────
        if (!userRepo.existsByEmail("user@enterprise.com")) {
            AppUser user = userRepo.save(AppUser.builder()
                    .name("Jordan Kim").email("user@enterprise.com")
                    .password(encoder.encode("user123"))
                    .role(Role.USER).accountStatus(AccountStatus.ACTIVE)
                    .createdAt(LocalDateTime.now()).build());

            AppUser staff = userRepo.findByEmail("staff@enterprise.com").orElseThrow();

            // Normal complaint
            Complaint c1 = complaintRepo.save(Complaint.builder()
                    .title("Login portal intermittent failures")
                    .description("The authentication service returns 502 errors ~30% of the time during peak hours (9-11am UTC).")
                    .status(ComplaintStatus.IN_PROGRESS).priority(Priority.HIGH)
                    .createdBy(user).assignedTo(staff)
                    .anonymous(false)
                    .createdAt(LocalDateTime.now().minusDays(3))
                    .updatedAt(LocalDateTime.now().minusHours(4)).build());

            // Anonymous complaint
            String alias = "Anonymous Reporter #" + (1000 + new Random().nextInt(8999));
            String token = com.enterprise.cms.service.AnonymityService.buildToken(user.getId(), 0L);
            Complaint c2 = complaintRepo.save(Complaint.builder()
                    .title("Manager engaging in favouritism during appraisals")
                    .description("Performance reviews are being influenced by personal relationships rather than merit. Multiple team members have noticed this pattern over the past two quarters.")
                    .status(ComplaintStatus.OPEN).priority(Priority.HIGH)
                    .createdBy(user).assignedTo(null)
                    .anonymous(true).anonymousAlias(alias).anonymousToken(token)
                    .createdAt(LocalDateTime.now().minusDays(1))
                    .updatedAt(LocalDateTime.now().minusDays(1)).build());

            // Update token with real id
            c2.setAnonymousToken(com.enterprise.cms.service.AnonymityService.buildToken(user.getId(), c2.getId()));
            complaintRepo.save(c2);

            // Another normal complaint
            complaintRepo.save(Complaint.builder()
                    .title("Payment gateway timeout on checkout")
                    .description("Multiple customers reporting payment failures. Transaction IDs generated but payments not completing.")
                    .status(ComplaintStatus.ESCALATED).priority(Priority.CRITICAL)
                    .createdBy(user).assignedTo(staff)
                    .anonymous(false)
                    .createdAt(LocalDateTime.now().minusHours(8))
                    .updatedAt(LocalDateTime.now().minusHours(2)).build());

            // Welcome notifications
            notifRepo.save(Notification.builder()
                    .user(user).title("Welcome to Complaint Management System!")
                    .message("Your account is active. You can now submit and track complaints — including anonymously.")
                    .type(Notification.NotificationType.SUCCESS).build());

            notifRepo.save(Notification.builder()
                    .user(user).title("Complaint Assigned")
                    .message("Your complaint 'Login portal intermittent failures' has been assigned to Alex Rivera.")
                    .type(Notification.NotificationType.INFO).complaintId(c1.getId()).build());

            log.info("✅ Demo data created (including 1 anonymous complaint)");
        }
    }
}
