package com.enterprise.cms.controller;

import com.enterprise.cms.entity.AppUser;
import com.enterprise.cms.service.NotificationService;
import com.enterprise.cms.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationApiController {

    private final NotificationService notifService;
    private final UserService userService;

    private AppUser user(UserDetails ud) {
        return userService.findByEmail(ud.getUsername()).orElseThrow();
    }

    @GetMapping("/count")
    public ResponseEntity<?> count(@AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.ok(Map.of("count", notifService.countUnread(user(ud))));
    }

    @PostMapping("/mark-all-read")
    public ResponseEntity<?> markAll(@AuthenticationPrincipal UserDetails ud) {
        notifService.markAllRead(user(ud));
        return ResponseEntity.ok(Map.of("ok", true));
    }
}
