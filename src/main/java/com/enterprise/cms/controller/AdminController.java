package com.enterprise.cms.controller;

import com.enterprise.cms.entity.*;
import com.enterprise.cms.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
@Slf4j
public class AdminController {

    private final ComplaintService complaintService;
    private final UserService userService;
    private final NotificationService notifService;
    private final AnonymityService anonymity;

    private AppUser current(UserDetails ud) {
        return userService.findByEmail(ud.getUsername()).orElseThrow();
    }

    private void common(Model model, UserDetails ud) {
        AppUser u = current(ud);
        model.addAttribute("currentUser", u);
        model.addAttribute("unreadCount", notifService.countUnread(u));
    }

    // ── Dashboard ─────────────────────────────────────────────────────────────
    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserDetails ud, Model model) {
        common(model, ud);
        AppUser admin = current(ud);

        var complaints = complaintService.getAll();

        // Build a map: complaintId -> displayName (admin sees real names + anon flag)
        Map<Long, String> displayNames = new HashMap<>();
        for (Complaint c : complaints) {
            displayNames.put(c.getId(), anonymity.displayName(c, admin));
        }

        model.addAttribute("complaints",       complaints);
        model.addAttribute("displayNames",     displayNames);
        model.addAttribute("totalComplaints",  complaintService.countAll());
        model.addAttribute("openComplaints",   complaintService.countByStatus(ComplaintStatus.OPEN));
        model.addAttribute("inProgress",       complaintService.countByStatus(ComplaintStatus.IN_PROGRESS));
        model.addAttribute("resolved",         complaintService.countByStatus(ComplaintStatus.RESOLVED));
        model.addAttribute("escalated",        complaintService.countByStatus(ComplaintStatus.ESCALATED));
        model.addAttribute("criticalCount",    complaintService.countByPriority(Priority.CRITICAL));
        model.addAttribute("anonymousCount",   complaintService.countAnonymous());
        model.addAttribute("staffList",        userService.findByRole(Role.STAFF));
        model.addAttribute("pendingStaffCount",userService.findPendingStaff().size());
        return "admin/dashboard";
    }

    // ── Users ─────────────────────────────────────────────────────────────────
    @GetMapping("/users")
    public String users(@AuthenticationPrincipal UserDetails ud, Model model) {
        common(model, ud);
        model.addAttribute("users",        userService.findNonAdmins());
        model.addAttribute("pendingStaff", userService.findPendingStaff());
        return "admin/users";
    }

    // ── Complaint actions ─────────────────────────────────────────────────────
    @PostMapping("/complaints/{id}/assign")
    public String assign(@PathVariable Long id,
                         @RequestParam Long staffId,
                         RedirectAttributes ra) {
        try { complaintService.assign(id, staffId); ra.addFlashAttribute("success", "Complaint assigned."); }
        catch (Exception e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/complaints/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try { complaintService.delete(id); ra.addFlashAttribute("success", "Complaint deleted."); }
        catch (Exception e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/admin/dashboard";
    }

    /**
     * Admin-only: reveal the real identity of an anonymous complaint submitter.
     * The action is logged so there is an audit trail every time identity is
     * accessed — ensuring the feature is not abused.
     */
    @GetMapping("/complaints/{id}/reveal")
    public String revealIdentity(@PathVariable Long id,
                                 @AuthenticationPrincipal UserDetails ud,
                                 Model model) {
        AppUser admin = current(ud);
        Complaint c   = complaintService.findById(id).orElseThrow();

        if (!c.isAnonymous()) {
            model.addAttribute("error", "This complaint is not anonymous.");
            return "redirect:/admin/dashboard";
        }

        // ★ AUDIT LOG — every reveal is recorded
        log.warn("AUDIT | Admin '{}' (id={}) revealed identity for anonymous complaint #{} submitted by '{}' (id={})",
                admin.getEmail(), admin.getId(),
                c.getId(),
                c.getCreatedBy().getEmail(), c.getCreatedBy().getId());

        common(model, ud);
        model.addAttribute("complaint",   c);
        model.addAttribute("realUser",    c.getCreatedBy());
        model.addAttribute("alias",       c.getAnonymousAlias());
        model.addAttribute("token",       c.getAnonymousToken());
        return "admin/reveal-identity";
    }

    // ── User actions ──────────────────────────────────────────────────────────
    @PostMapping("/users/{id}/approve")
    public String approve(@PathVariable Long id, RedirectAttributes ra) {
        try {
            AppUser u = userService.approveStaff(id);
            notifService.success(u, "Account Approved",
                    "Your staff account has been approved. You can now log in.", null);
            ra.addFlashAttribute("success", "Staff approved.");
        } catch (Exception e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/block")
    public String block(@PathVariable Long id, RedirectAttributes ra) {
        try { userService.blockUser(id); ra.addFlashAttribute("success", "User blocked."); }
        catch (Exception e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/unblock")
    public String unblock(@PathVariable Long id, RedirectAttributes ra) {
        try { userService.unblockUser(id); ra.addFlashAttribute("success", "User unblocked."); }
        catch (Exception e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/role")
    public String changeRole(@PathVariable Long id,
                             @RequestParam Role role,
                             RedirectAttributes ra) {
        try { userService.changeRole(id, role); ra.addFlashAttribute("success", "Role updated."); }
        catch (Exception e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/admin/users";
    }
}
