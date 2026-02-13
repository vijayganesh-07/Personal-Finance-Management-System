package com.finance.demo.repository;

import com.finance.demo.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByMemberMemberId(Long memberId);

    List<Transaction> findByCategoryCategoryId(Integer categoryId);

    List<Transaction> findByUser(com.finance.demo.entity.User user);
}
