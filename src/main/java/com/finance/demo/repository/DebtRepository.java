package com.finance.demo.repository;

import com.finance.demo.entity.Debt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DebtRepository extends JpaRepository<Debt, Long> {
    List<Debt> findByMemberMemberId(Long memberId);

    List<Debt> findByUser(com.finance.demo.entity.User user);

    List<Debt> findByMember(com.finance.demo.entity.FamilyMember member);
}
