package com.enterprise.cms.controller;

import com.enterprise.cms.dto.ComplaintRequest;
import com.enterprise.cms.entity.AppUser;
import com.enterprise.cms.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final ComplaintService complaintService;
    private final UserService userService;
    private final NotificationService notifService;
    private final FileStorageService fileStorage;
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
        common(model, ud);
        AppUser user = current(ud);
        var complaints = complaintService.getByUser(user);

        // Build display names: user always sees own name; alias shown for anon to others
        java.util.Map<Long, String> displayNames = new java.util.HashMap<>();
        for (var c : complaints) displayNames.put(c.getId(), anonymity.displayName(c, user));

        model.addAttribute("complaints",   complaints);
        model.addAttribute("displayNames", displayNames);
        return "user/dashboard";
    }

    @GetMapping("/complaints/new")
    public String newComplaintPage(@AuthenticationPrincipal UserDetails ud, Model model) {
        common(model, ud);
        return "user/new-complaint";
    }

    @PostMapping("/complaints/create")
    public String create(@AuthenticationPrincipal UserDetails ud,
                         @RequestParam String title,
                         @RequestParam String description,
                         @RequestParam(defaultValue = "MEDIUM") String priority,
                         @RequestParam(value = "image", required = false) MultipartFile image,
                         @RequestParam(value = "anonymous", required = false) String anonParam,
                         RedirectAttributes ra,
                         Model model) {

        if (title == null || title.isBlank()) {
            common(model, ud);
            model.addAttribute("error", "Title is required.");
            return "user/new-complaint";
        }
        if (description == null || description.isBlank()) {
            common(model, ud);
            model.addAttribute("error", "Description is required.");
            return "user/new-complaint";
        }

        try {
            AppUser user = current(ud);

            ComplaintRequest req = new ComplaintRequest();
            req.setTitle(title.trim());
            req.setDescription(description.trim());
            req.setPriority(com.enterprise.cms.entity.Priority.valueOf(priority));
            req.setAnonymous("on".equals(anonParam) || "true".equals(anonParam));

            String imagePath = null;
            if (image != null && !image.isEmpty()) imagePath = fileStorage.store(image);

            complaintService.create(req, user, imagePath);

            if (req.isAnonymous()) ra.addFlashAttribute("success", "✓ Anonymous complaint submitted. Your identity is protected.");
            else                   ra.addFlashAttribute("success", "✓ Complaint submitted successfully.");

            return "redirect:/user/dashboard";
        } catch (Exception e) {
            common(model, ud);
            model.addAttribute("error", e.getMessage());
            return "user/new-complaint";
        }
    }

    @GetMapping("/notifications")
    public String notifications(@AuthenticationPrincipal UserDetails ud, Model model) {
        common(model, ud);
        AppUser user = current(ud);
        model.addAttribute("allNotifications", notifService.getAll(user));
        notifService.markAllRead(user);
        return "user/notifications";
    }

    @PostMapping("/notifications/mark-read")
    @ResponseBody
    public String markRead(@AuthenticationPrincipal UserDetails ud) {
        notifService.markAllRead(current(ud));
        return "ok";
    }
}
