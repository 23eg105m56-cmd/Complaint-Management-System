package com.enterprise.cms.controller;

import com.enterprise.cms.entity.*;
import com.enterprise.cms.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/staff")
@RequiredArgsConstructor
public class StaffController {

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

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserDetails ud, Model model) {
        AppUser staff = current(ud);
        common(model, ud);

        var complaints = complaintService.getByStaff(staff);

        // Staff sees aliases for anonymous complaints, never real names
        Map<Long, String> displayNames = new HashMap<>();
        for (Complaint c : complaints) {
            displayNames.put(c.getId(), anonymity.displayName(c, staff));
        }

        model.addAttribute("complaints",   complaints);
        model.addAttribute("displayNames", displayNames);
        model.addAttribute("inProgress",   complaints.stream().filter(c -> c.getStatus() == ComplaintStatus.IN_PROGRESS).count());
        model.addAttribute("onHold",       complaints.stream().filter(c -> c.getStatus() == ComplaintStatus.ON_HOLD).count());
        model.addAttribute("resolved",     complaints.stream().filter(c -> c.getStatus() == ComplaintStatus.RESOLVED).count());
        model.addAttribute("escalated",    complaints.stream().filter(c -> c.getStatus() == ComplaintStatus.ESCALATED).count());
        return "staff/dashboard";
    }

    @PostMapping("/complaints/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam ComplaintStatus status,
                               @RequestParam(required = false) String note,
                               RedirectAttributes ra) {
        try {
            complaintService.updateStatus(id, status, note);
            ra.addFlashAttribute("success", "Status updated to " + status.name().replace("_", " "));
        } catch (Exception e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/staff/dashboard";
    }
}
