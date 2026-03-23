package com.enterprise.cms.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "complaints")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class Complaint {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING) @Column(nullable = false)
    @Builder.Default
    private ComplaintStatus status = ComplaintStatus.OPEN;

    @Enumerated(EnumType.STRING) @Column(nullable = false)
    @Builder.Default
    private Priority priority = Priority.MEDIUM;

    // The actual submitter — always stored internally for admin audit
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "created_by_id", nullable = false)
    private AppUser createdBy;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "assigned_to_id")
    private AppUser assignedTo;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    // Optional image attachment
    private String imagePath;

    @Column(columnDefinition = "TEXT")
    private String statusNote;

    // ─── ANONYMOUS COMPLAINT FIELDS ───────────────────────────────────────────

    /**
     * When true, the submitter's identity is hidden from STAFF and other users.
     * Only ADMIN can reveal the true identity via the audit trail.
     */
    @Column(nullable = false)
    @Builder.Default
    private boolean anonymous = false;

    /**
     * A stable, public-facing alias shown instead of the real name for anonymous
     * complaints. Generated once at submission (e.g. "Anonymous Whistleblower #4782").
     * Consistent per complaint so staff can refer to the reporter without knowing
     * who they are.
     */
    private String anonymousAlias;

    /**
     * One-way SHA-256 token derived from the user ID + complaint ID, stored so
     * admins can cross-reference multiple anonymous complaints from the same person
     * without revealing the real account. Never displayed directly.
     */
    private String anonymousToken;
}
