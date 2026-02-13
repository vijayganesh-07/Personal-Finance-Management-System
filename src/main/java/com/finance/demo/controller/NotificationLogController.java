package com.finance.demo.controller;

import com.finance.demo.entity.NotificationLog;
import com.finance.demo.repository.NotificationLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationLogController {

    @Autowired
    private NotificationLogRepository notificationLogRepository;

    // Get all notifications
    @GetMapping
    public List<NotificationLog> getAllNotifications() {
        return notificationLogRepository.findAll();
    }

    // Get notifications by FD ID
    @GetMapping("/fd/{fdId}")
    public List<NotificationLog> getByFdId(@PathVariable Long fdId) {
        return notificationLogRepository.findByFixedDepositFdId(fdId);
    }

    // Create a new notification log (manual or by scheduler)
    @PostMapping
    public NotificationLog createNotification(@RequestBody NotificationLog log) {
        return notificationLogRepository.save(log);
    }

    // Delete a log (optional cleanup end point)
    @DeleteMapping("/{id}")
    public void deleteNotification(@PathVariable Long id) {
        notificationLogRepository.deleteById(id);
    }
}
