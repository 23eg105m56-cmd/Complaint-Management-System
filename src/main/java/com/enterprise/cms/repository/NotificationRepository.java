package com.enterprise.cms.repository;

import com.enterprise.cms.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserOrderByCreatedAtDesc(AppUser user);
    List<Notification> findByUserAndReadFalseOrderByCreatedAtDesc(AppUser user);
    long countByUserAndReadFalse(AppUser user);

    @Modifying @Transactional
    @Query("UPDATE Notification n SET n.read = true WHERE n.user = :user")
    void markAllReadByUser(AppUser user);
}
