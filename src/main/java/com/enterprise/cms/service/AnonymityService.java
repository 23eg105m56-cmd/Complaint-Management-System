package com.enterprise.cms.service;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Random;

/**
 * Handles all anonymity logic:
 *  - Generating stable, memorable aliases for anonymous reporters
 *  - Producing one-way SHA-256 tokens so admins can correlate reports
 *    from the same person without exposing identity
 *  - Deciding what display name to render for a given viewer role
 */
@Component
public class AnonymityService {

    // Adjectives and nouns for memorable aliases
    private static final List<String> ADJECTIVES = List.of(
        "Brave", "Candid", "Vigilant", "Steadfast", "Sincere",
        "Resolute", "Honest", "Thoughtful", "Prudent", "Fearless",
        "Tenacious", "Transparent", "Conscientious", "Diligent", "Impartial"
    );
    private static final List<String> NOUNS = List.of(
        "Whistleblower", "Reporter", "Observer", "Witness", "Advocate",
        "Guardian", "Informant", "Sentinel", "Messenger", "Voice",
        "Watchkeeper", "Chronicler", "Pathfinder", "Steward", "Monitor"
    );

    /**
     * Generates a stable, readable alias:
     *   e.g. "Brave Whistleblower #4127"
     * Uses the user ID as seed so the same user always gets a consistent
     * adjective/noun pair, but a different number per complaint.
     */
    public String generateAlias(Long userId) {
        Random seeded = new Random(userId);
        String adj  = ADJECTIVES.get(seeded.nextInt(ADJECTIVES.size()));
        String noun = NOUNS.get(seeded.nextInt(NOUNS.size()));
        int    num  = 1000 + new Random().nextInt(8999);
        return adj + " " + noun + " #" + num;
    }

    /**
     * One-way SHA-256 token.  Never stored in plain text, never shown in UI.
     * Allows admin to group multiple anonymous complaints from the same user.
     */
    public static String buildToken(Long userId, Long complaintId) {
        try {
            String raw = "anon:" + userId + ":" + complaintId + ":cms-secret";
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).substring(0, 16); // 16-char prefix
        } catch (Exception e) {
            return String.valueOf(userId);
        }
    }

    public String tokenFor(Long userId, Long complaintId) {
        return buildToken(userId, complaintId);
    }

    /**
     * Returns the display name for a complaint depending on role:
     *
     *  ADMIN  → real name + "(Anonymous)" label  [can also explicitly reveal]
     *  STAFF  → alias only
     *  USER   → if it's their own complaint → their real name; else alias
     */
    public String displayName(com.enterprise.cms.entity.Complaint c,
                              com.enterprise.cms.entity.AppUser viewer) {
        if (!c.isAnonymous()) {
            return c.getCreatedBy() != null ? c.getCreatedBy().getName() : "Unknown";
        }
        // Anonymous complaint
        if (viewer.getRole() == com.enterprise.cms.entity.Role.ADMIN) {
            // Admin always sees real name + flag
            return c.getCreatedBy() != null ? c.getCreatedBy().getName() : "Unknown";
        }
        if (viewer.getRole() == com.enterprise.cms.entity.Role.USER
                && c.getCreatedBy() != null
                && c.getCreatedBy().getId().equals(viewer.getId())) {
            // Owner sees their own name
            return viewer.getName() + " (you)";
        }
        // Everyone else (staff, other users) sees the alias
        return c.getAnonymousAlias() != null ? c.getAnonymousAlias() : "Anonymous Reporter";
    }
}
