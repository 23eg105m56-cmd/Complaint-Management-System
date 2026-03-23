package com.enterprise.cms.controller;

import com.enterprise.cms.entity.AppUser;
import com.enterprise.cms.entity.Role;
import com.enterprise.cms.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final UserService userService;

    /**
     * Root redirect: if already logged in, go to the correct dashboard.
     * If not authenticated, go to login. This prevents a 403 on /.
     */
    @GetMapping("/")
    public String home(@AuthenticationPrincipal UserDetails ud) {
        if (ud == null) return "redirect:/auth/login";
        return userService.findByEmail(ud.getUsername())
                .map(u -> switch (u.getRole()) {
                    case ADMIN -> "redirect:/admin/dashboard";
                    case STAFF -> "redirect:/staff/dashboard";
                    case USER  -> "redirect:/user/dashboard";
                })
                .orElse("redirect:/auth/login");
    }
}
