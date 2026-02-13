package com.finance.demo.controller;

import com.finance.demo.entity.FamilyMember;
import com.finance.demo.entity.Transaction;
import com.finance.demo.entity.FixedDeposit;
import com.finance.demo.repository.FamilyMemberRepository;
import com.finance.demo.repository.TransactionRepository;
import com.finance.demo.repository.FixedDepositRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private FamilyMemberRepository familyMemberRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private FixedDepositRepository fixedDepositRepository;

    // Total income and expense by member
    @GetMapping("/member-summary")
    public List<Map<String, Object>> getSummaryByMember() {
        List<FamilyMember> members = familyMemberRepository.findAll();
        List<Transaction> txns = transactionRepository.findAll();

        return members.stream().map(member -> {
            BigDecimal income = txns.stream()
                .filter(t -> t.getMember().getMemberId().equals(member.getMemberId()) && 
                             t.getCategory() != null &&
                             "INCOME".equalsIgnoreCase(t.getCategory().getType().name()))
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal expense = txns.stream()
                .filter(t -> t.getMember().getMemberId().equals(member.getMemberId()) && 
                             t.getCategory() != null &&
                             "EXPENSE".equalsIgnoreCase(t.getCategory().getType().name()))
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, Object> map = new LinkedHashMap<>();
            map.put("memberName", member.getName());
            map.put("relationship", member.getRelationship());
            map.put("totalIncome", income);
            map.put("totalExpense", expense);
            return map;
        }).collect(Collectors.toList());
    }

    // Fixed deposits grouped by bank
    @GetMapping("/fd-by-bank")
    public Map<String, BigDecimal> getFDsByBank() {
        List<FixedDeposit> fds = fixedDepositRepository.findAll();

        return fds.stream()
            .collect(Collectors.groupingBy(
                FixedDeposit::getBankName,
                Collectors.reducing(BigDecimal.ZERO, FixedDeposit::getPrincipalAmount, BigDecimal::add)
            ));
    }

    // Total maturity value of active FDs
    @GetMapping("/total-maturity-amount")
    public BigDecimal getTotalMaturityAmount() {
        return fixedDepositRepository.findAll().stream()
            .filter(fd -> "ACTIVE".equalsIgnoreCase(fd.getStatus().name()))
            .map(fd -> Optional.ofNullable(fd.getMaturityAmount()).orElse(BigDecimal.ZERO))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
