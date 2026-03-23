package com.enterprise.cms.controller;

import com.enterprise.cms.dto.RegisterRequest;
import com.enterprise.cms.service.AuthService;
import com.enterprise.cms.service.UserService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    // ── Login page ────────────────────────────────────────────────────────────
    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error,
                            @RequestParam(required = false) String logout,
                            @RequestParam(required = false) String registered,
                            Model model) {
        if (error != null) {
            String msg = switch (error) {
                case "pending" -> "Your staff account is pending admin approval.";
                case "blocked" -> "Your account has been blocked. Contact support.";
                case "access"  -> "You don't have permission to access that page.";
                default        -> "Invalid email or password. Please try again.";
            };
            model.addAttribute("error", msg);
        }
        if (logout     != null) model.addAttribute("message", "You've been signed out successfully.");
        if (registered != null) model.addAttribute("message", "Account created! Please sign in.");
        return "auth/login";
    }

    // ── Login form POST ───────────────────────────────────────────────────────
    @PostMapping("/login")
    public String login(@RequestParam String email,
                        @RequestParam String password,
                        HttpServletResponse response,
                        Model model) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            model.addAttribute("error", "Email and password are required.");
            return "auth/login";
        }
        try {
            // Build a LoginRequest manually
            com.enterprise.cms.dto.LoginRequest req = new com.enterprise.cms.dto.LoginRequest();
            req.setEmail(email.trim());
            req.setPassword(password);

            String token    = authService.login(req);
            String redirect = authService.redirect(email.trim());

            Cookie cookie = new Cookie("jwt", token);
            cookie.setHttpOnly(true);
            cookie.setPath("/");
            cookie.setMaxAge(86400); // 24 hours
            response.addCookie(cookie);

            log.info("User '{}' logged in, redirecting to {}", email, redirect);
            return "redirect:" + redirect;

        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : "";
            log.debug("Login failed for '{}': {}", email, msg);
            if (msg.contains("PENDING"))  return "redirect:/auth/login?error=pending";
            if (msg.contains("BLOCKED"))  return "redirect:/auth/login?error=blocked";
            model.addAttribute("error", "Invalid email or password. Please try again.");
            return "auth/login";
        }
    }

    // ── Register page ─────────────────────────────────────────────────────────
    @GetMapping("/register")
    public String registerPage() {
        return "auth/register";
    }

    // ── Register form POST ────────────────────────────────────────────────────
    @PostMapping("/register")
    public String register(@RequestParam String name,
                           @RequestParam String email,
                           @RequestParam String password,
                           RedirectAttributes ra,
                           Model model) {
        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            model.addAttribute("error", "All fields are required.");
            return "auth/register";
        }
        if (password.length() < 6) {
            model.addAttribute("error", "Password must be at least 6 characters.");
            return "auth/register";
        }
        try {
            RegisterRequest req = new RegisterRequest();
            req.setName(name.trim());
            req.setEmail(email.trim());
            req.setPassword(password);
            authService.registerUser(req);
            return "redirect:/auth/login?registered=true";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            return "auth/register";
        }
    }

    // ── Staff register page ───────────────────────────────────────────────────
    @GetMapping("/register-staff")
    public String registerStaffPage() {
        return "auth/register-staff";
    }

    // ── Staff register POST ───────────────────────────────────────────────────
    @PostMapping("/register-staff")
    public String registerStaff(@RequestParam String name,
                                @RequestParam String email,
                                @RequestParam String password,
                                RedirectAttributes ra,
                                Model model) {
        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            model.addAttribute("error", "All fields are required.");
            return "auth/register-staff";
        }
        if (password.length() < 6) {
            model.addAttribute("error", "Password must be at least 6 characters.");
            return "auth/register-staff";
        }
        try {
            RegisterRequest req = new RegisterRequest();
            req.setName(name.trim());
            req.setEmail(email.trim());
            req.setPassword(password);
            authService.registerStaff(req);
            ra.addFlashAttribute("message",
                    "Staff registration submitted! Your account will be activated after admin approval.");
            return "redirect:/auth/login?registered=true";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            return "auth/register-staff";
        }
    }

    // ── Logout ────────────────────────────────────────────────────────────────
    @GetMapping("/logout")
    public String logout(HttpServletResponse response) {
        Cookie c = new Cookie("jwt", "");
        c.setMaxAge(0);
        c.setPath("/");
        c.setHttpOnly(true);
        response.addCookie(c);
        return "redirect:/auth/login?logout=true";
    }
}
