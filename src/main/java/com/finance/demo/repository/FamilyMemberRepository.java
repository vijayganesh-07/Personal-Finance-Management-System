package com.finance.demo.repository;

import com.finance.demo.entity.FamilyMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FamilyMemberRepository extends JpaRepository<FamilyMember, Long> {
    List<FamilyMember> findByUserUserId(Long userId);

    boolean existsByNameAndUser(String name, com.finance.demo.entity.User user);

    List<FamilyMember> findByUser(com.finance.demo.entity.User user);
}
