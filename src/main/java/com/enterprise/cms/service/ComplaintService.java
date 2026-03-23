package com.enterprise.cms.service;

import com.enterprise.cms.dto.ComplaintRequest;
import com.enterprise.cms.entity.*;
import com.enterprise.cms.repository.ComplaintRepository;
import com.enterprise.cms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ComplaintService {

    private final ComplaintRepository repo;
    private final UserRepository userRepo;
    private final NotificationService notif;
    private final AnonymityService anonymity;

    @Transactional
    public Complaint create(ComplaintRequest req, AppUser user, String imagePath) {
        Complaint.ComplaintBuilder builder = Complaint.builder()
                .title(req.getTitle())
                .description(req.getDescription())
                .priority(req.getPriority())
                .status(ComplaintStatus.OPEN)
                .createdBy(user)
                .imagePath(imagePath)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now());

        if (req.isAnonymous()) {
            // Generate alias first with placeholder complaint id (0)
            String alias = anonymity.generateAlias(user.getId());
            builder.anonymous(true)
                   .anonymousAlias(alias)
                   .anonymousToken("pending"); // will update after save
        }

        Complaint saved = repo.save(builder.build());

        // Now that we have the real ID, compute the final token
        if (req.isAnonymous()) {
            saved.setAnonymousToken(anonymity.tokenFor(user.getId(), saved.getId()));
            saved = repo.save(saved);
        }

        // Notify submitter — avoid leaking identity in notification message
        if (req.isAnonymous()) {
            notif.success(user,
                    "Anonymous Complaint Submitted",
                    "Your complaint has been submitted anonymously. Your identity will not be visible to staff.",
                    saved.getId());
        } else {
            notif.success(user,
                    "Complaint Submitted",
                    "Your complaint '" + req.getTitle() + "' has been submitted and is awaiting review.",
                    saved.getId());
        }

        return saved;
    }

    public List<Complaint> getAll()                         { return repo.findAllByOrderByCreatedAtDesc(); }
    public List<Complaint> getByUser(AppUser u)             { return repo.findByCreatedByOrderByCreatedAtDesc(u); }
    public List<Complaint> getByStaff(AppUser s)            { return repo.findByAssignedToOrderByCreatedAtDesc(s); }
    public Optional<Complaint> findById(Long id)            { return repo.findById(id); }
    public long countAll()                                  { return repo.count(); }
    public long countByStatus(ComplaintStatus s)            { return repo.countByStatus(s); }
    public long countByPriority(Priority p)                 { return repo.countByPriority(p); }
    public long countAnonymous()                            { return repo.countByAnonymousTrue(); }

    @Transactional
    public Complaint assign(Long complaintId, Long staffId) {
        Complaint c = repo.findById(complaintId).orElseThrow();
        AppUser staff = userRepo.findById(staffId).orElseThrow();
        c.setAssignedTo(staff);
        c.setStatus(ComplaintStatus.IN_PROGRESS);
        c.setUpdatedAt(LocalDateTime.now());
        Complaint saved = repo.save(c);

        // Notify submitter — if anonymous, keep message generic
        String title = c.isAnonymous() ? "Your Anonymous Complaint Has Been Assigned"
                                        : "Complaint Assigned";
        String msg = c.isAnonymous()
                ? "Your anonymous complaint has been assigned to a staff member and is now IN PROGRESS."
                : "Your complaint '" + c.getTitle() + "' has been assigned to " + staff.getName() + " and is now IN PROGRESS.";
        notif.info(c.getCreatedBy(), title, msg, c.getId());

        return saved;
    }

    @Transactional
    public Complaint updateStatus(Long complaintId, ComplaintStatus newStatus, String note) {
        Complaint c = repo.findById(complaintId).orElseThrow();
        ComplaintStatus old = c.getStatus();
        c.setStatus(newStatus);
        c.setStatusNote(note);
        c.setUpdatedAt(LocalDateTime.now());
        Complaint saved = repo.save(c);

        Notification.NotificationType type = switch (newStatus) {
            case RESOLVED   -> Notification.NotificationType.SUCCESS;
            case ESCALATED  -> Notification.NotificationType.ERROR;
            case ON_HOLD    -> Notification.NotificationType.WARNING;
            default         -> Notification.NotificationType.INFO;
        };

        String label = newStatus.name().replace("_", " ");
        String title = c.isAnonymous() ? "Anonymous Complaint Status Updated"
                                        : "Status Updated: " + label;
        String msg   = c.isAnonymous()
                ? "The status of your anonymous complaint changed to " + label + "."
                        + (note != null && !note.isEmpty() ? " Note: " + note : "")
                : "Your complaint '" + c.getTitle() + "' status changed from "
                        + old.name().replace("_", " ") + " to " + label + "."
                        + (note != null && !note.isEmpty() ? " Note: " + note : "");
        notif.send(c.getCreatedBy(), title, msg, type, c.getId());

        return saved;
    }

    @Transactional
    public void delete(Long id) { repo.deleteById(id); }
}
