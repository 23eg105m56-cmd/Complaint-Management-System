package com.enterprise.cms.service;

import com.enterprise.cms.entity.*;
import com.enterprise.cms.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repo;

    public void send(AppUser user, String title, String message,
                     Notification.NotificationType type, Long complaintId) {
        repo.save(Notification.builder()
                .user(user).title(title).message(message)
                .type(type).complaintId(complaintId).build());
    }

    public void info   (AppUser u, String t, String m, Long id) { send(u, t, m, Notification.NotificationType.INFO,    id); }
    public void success(AppUser u, String t, String m, Long id) { send(u, t, m, Notification.NotificationType.SUCCESS, id); }
    public void warning(AppUser u, String t, String m, Long id) { send(u, t, m, Notification.NotificationType.WARNING, id); }
    public void error  (AppUser u, String t, String m, Long id) { send(u, t, m, Notification.NotificationType.ERROR,   id); }

    public List<Notification> getAll   (AppUser u) { return repo.findByUserOrderByCreatedAtDesc(u); }
    public List<Notification> getUnread(AppUser u) { return repo.findByUserAndReadFalseOrderByCreatedAtDesc(u); }
    public long countUnread(AppUser u) { return repo.countByUserAndReadFalse(u); }

    @Transactional public void markAllRead(AppUser u) { repo.markAllReadByUser(u); }
    @Transactional public void markRead(Long id) {
        repo.findById(id).ifPresent(n -> { n.setRead(true); repo.save(n); });
    }
}
