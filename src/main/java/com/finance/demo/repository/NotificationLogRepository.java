package com.finance.demo.repository;

import com.finance.demo.entity.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
    List<NotificationLog> findByFixedDepositFdId(Long fdId);
}
