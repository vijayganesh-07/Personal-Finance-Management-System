package com.finance.demo.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "debts")
public class Debt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long debtId;

    @ManyToOne
    @JoinColumn(name = "member_id", nullable = false)
    private FamilyMember member;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LenderType lenderType;

    @Column(nullable = false)
    private String lenderName;

    private String loanAccountNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DebtType debtType;

    @Column(nullable = false)
    private Double principalAmount;

    private Double interestRate;
    private Double outstandingAmount;
    private Double emiAmount;

    @Column(columnDefinition = "int CHECK (emi_date_day BETWEEN 1 AND 31)")
    private Integer emiDateDay;

    @Column(nullable = false)
    private LocalDate startDate;

    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    private Status status;

    private String remarks;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public enum LenderType {
        BANK, NBFC, APP, PERSON, OTHER
    }

    public enum DebtType {
        LOAN_TAKEN, MONEY_LENT
    }

    public enum Status {
        ACTIVE, CLOSED
    }

    // Getters and Setters

    public Long getDebtId() {
        return debtId;
    }

    public void setDebtId(Long debtId) {
        this.debtId = debtId;
    }

    public FamilyMember getMember() {
        return member;
    }

    public void setMember(FamilyMember member) {
        this.member = member;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public LenderType getLenderType() {
        return lenderType;
    }

    public void setLenderType(LenderType lenderType) {
        this.lenderType = lenderType;
    }

    public String getLenderName() {
        return lenderName;
    }

    public void setLenderName(String lenderName) {
        this.lenderName = lenderName;
    }

    public String getLoanAccountNumber() {
        return loanAccountNumber;
    }

    public void setLoanAccountNumber(String loanAccountNumber) {
        this.loanAccountNumber = loanAccountNumber;
    }

    public DebtType getDebtType() {
        return debtType;
    }

    public void setDebtType(DebtType debtType) {
        this.debtType = debtType;
    }

    public Double getPrincipalAmount() {
        return principalAmount;
    }

    public void setPrincipalAmount(Double double1) {
        this.principalAmount = double1;
    }

    public Double getInterestRate() {
        return interestRate;
    }

    public void setInterestRate(Double double1) {
        this.interestRate = double1;
    }

    public Double getOutstandingAmount() {
        return outstandingAmount;
    }

    public void setOutstandingAmount(Double double1) {
        this.outstandingAmount = double1;
    }

    public Double getEmiAmount() {
        return emiAmount;
    }

    public void setEmiAmount(Double double1) {
        this.emiAmount = double1;
    }

    public Integer getEmiDateDay() {
        return emiDateDay;
    }

    public void setEmiDateDay(Integer emiDateDay) {
        this.emiDateDay = emiDateDay;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
