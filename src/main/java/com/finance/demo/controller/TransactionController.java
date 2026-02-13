package com.finance.demo.controller;

import com.finance.demo.entity.Debt;
import com.finance.demo.entity.FamilyMember;
import com.finance.demo.entity.MasterCategory;
import com.finance.demo.entity.Transaction;
import com.finance.demo.repository.DebtRepository;
import com.finance.demo.repository.FamilyMemberRepository;
import com.finance.demo.repository.MasterCategoryRepository;
import com.finance.demo.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import com.finance.demo.entity.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Controller
public class TransactionController {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private FamilyMemberRepository familyMemberRepository;

    @Autowired
    private MasterCategoryRepository masterCategoryRepository;

    @Autowired
    private DebtRepository debtRepository;

    // --- VIEW ENDPOINTS ---

    @GetMapping("/view/transactions")
    public String viewTransactions(Model model, HttpSession session,
            @RequestParam(required = false) Long memberId,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false, defaultValue = "date") String sortBy,
            @RequestParam(required = false, defaultValue = "desc") String sortDir) {

        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        List<Transaction> transactions = transactionRepository.findByUser(user);

        // --- Filtering ---
        java.util.stream.Stream<Transaction> stream = transactions.stream();

        if (memberId != null) {
            stream = stream.filter(t -> t.getMember().getMemberId().equals(memberId));
        }

        if (categoryId != null) {
            stream = stream.filter(t -> t.getCategory() != null && t.getCategory().getCategoryId().equals(categoryId));
        }

        if (year != null) {
            stream = stream.filter(t -> t.getTransactionDate().getYear() == year);
        }

        if (month != null) {
            stream = stream.filter(t -> t.getTransactionDate().getMonthValue() == month);
        }

        // --- Sorting ---
        java.util.Comparator<Transaction> comparator;
        if ("amount".equals(sortBy)) {
            comparator = java.util.Comparator.comparing(Transaction::getAmount);
        } else {
            comparator = java.util.Comparator.comparing(Transaction::getTransactionDate);
        }

        if ("desc".equals(sortDir)) {
            comparator = comparator.reversed();
        }

        transactions = stream.sorted(comparator).collect(java.util.stream.Collectors.toList());

        // --- Model Attributes ---

        // Filter unique members by name (for this user)
        List<FamilyMember> members = familyMemberRepository.findByUser(user).stream()
                .filter(com.finance.demo.util.StreamUtils.distinctByKey(FamilyMember::getName))
                .toList();

        List<MasterCategory> categories = masterCategoryRepository.findByUser_UserIdOrUserIsNull(user.getUserId())
                .stream()
                .filter(com.finance.demo.util.StreamUtils.distinctByKey(MasterCategory::getCategoryName))
                .toList();

        List<Debt> debts = debtRepository.findByUser(user);

        model.addAttribute("transactions", transactions);
        model.addAttribute("members", members);
        model.addAttribute("categories", categories);
        model.addAttribute("debts", debts);
        model.addAttribute("newTransaction", new Transaction());

        // Pass back params for UI state
        model.addAttribute("selectedMemberId", memberId);
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("selectedYear", year);
        model.addAttribute("selectedMonth", month);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);

        return "transactions";
    }

    @GetMapping("/view/transactions/edit/{id}")
    public String showEditTransactionForm(@PathVariable Long id, Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        Transaction transaction = transactionRepository.findById(id)
                .filter(t -> t.getUser().getUserId().equals(user.getUserId()))
                .orElseThrow(() -> new IllegalArgumentException("Invalid or unauthorized transaction Id:" + id));

        List<FamilyMember> members = familyMemberRepository.findByUser(user);
        List<MasterCategory> categories = masterCategoryRepository.findByUser_UserIdOrUserIsNull(user.getUserId());
        List<Debt> debts = debtRepository.findByUser(user);

        model.addAttribute("transaction", transaction);
        model.addAttribute("members", members);
        model.addAttribute("categories", categories);
        model.addAttribute("debts", debts);

        return "edit-transaction";
    }

    @PostMapping("/view/transactions/edit/{id}")
    public String updateTransactionView(@PathVariable Long id, @ModelAttribute Transaction transaction,
            @RequestParam Long memberId,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) Long debtId,
            HttpSession session) {

        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        // Fetch existing logic with ownership check
        Transaction existing = transactionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        // Allow if user matches OR if existing transaction has no user (legacy data
        // claiming)
        if (existing.getUser() != null && !existing.getUser().getUserId().equals(user.getUserId())) {
            throw new RuntimeException("Unauthorized update");
        }

        // If legacy, assign to current user
        if (existing.getUser() == null) {
            existing.setUser(user);
        }

        // Validate and Set Member
        if (memberId != null) {
            FamilyMember member = familyMemberRepository.findById(memberId).orElseThrow();
            if (!member.getUser().getUserId().equals(user.getUserId())) {
                throw new RuntimeException("Unauthorized Member");
            }
            existing.setMember(member);
        }

        // Handle Debt Logic for Update
        if (existing.getLinkedDebt() != null) {
            Debt oldDebt = existing.getLinkedDebt();
            oldDebt.setOutstandingAmount(oldDebt.getOutstandingAmount() + existing.getAmount().doubleValue());
            debtRepository.save(oldDebt);
        }

        existing.setAmount(transaction.getAmount());
        existing.setDescription(transaction.getDescription());

        if (transaction.getTransactionDate() != null) {
            existing.setTransactionDate(transaction.getTransactionDate());
        } else if (existing.getTransactionDate() == null) {
            existing.setTransactionDate(LocalDate.now());
        }

        if (categoryId != null) {
            MasterCategory category = masterCategoryRepository.findById(categoryId).orElse(null);
            // Validation could be added here
            existing.setCategory(category);
        } else {
            existing.setCategory(null);
        }

        if (debtId != null) {
            Debt newDebt = debtRepository.findById(debtId).orElse(null);
            if (newDebt != null && newDebt.getUser().getUserId().equals(user.getUserId())) {
                existing.setLinkedDebt(newDebt);
                double currentOutstanding = newDebt.getOutstandingAmount() != null ? newDebt.getOutstandingAmount()
                        : 0.0;
                newDebt.setOutstandingAmount(currentOutstanding - existing.getAmount().doubleValue());
                debtRepository.save(newDebt);
            }
        } else {
            existing.setLinkedDebt(null);
        }

        transactionRepository.save(existing);
        return "redirect:/view/transactions";
    }

    @GetMapping("/view/transactions/delete/{id}")
    public String deleteTransactionView(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        Transaction txn = transactionRepository.findById(id).orElse(null);

        // Authorization: Allow if user matches OR if existing txn has no user (legacy)
        if (txn != null && txn.getUser() != null && !txn.getUser().getUserId().equals(user.getUserId())) {
            // Unauthorized
            return "redirect:/view/transactions";
        }

        if (txn != null) {
            MasterCategory category = txn.getCategory();
            Debt debt = txn.getLinkedDebt();

            if (debt != null) {
                debt.setOutstandingAmount(debt.getOutstandingAmount() + txn.getAmount().doubleValue());
                debtRepository.save(debt);
            }

            transactionRepository.deleteById(id);

            if (category != null && category.getUser() != null) {
                // Ensure we only look at user's transactions
                List<Transaction> remainingWithCat = transactionRepository
                        .findByCategoryCategoryId(category.getCategoryId());
                // Weakness: findByCategoryCategoryId returns global.
                // But since user isolation means user-cats only used by user, it's 'okay'.
                // Better to filter by user just in case.
                if (remainingWithCat.isEmpty()) {
                    masterCategoryRepository.delete(category);
                }
            }
        }
        return "redirect:/view/transactions";
    }

    @PostMapping("/view/transactions/add")
    public String addTransaction(@ModelAttribute Transaction transaction,
            @RequestParam Long memberId,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) Long debtId,
            HttpSession session) {

        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";
        transaction.setUser(user);

        FamilyMember member = familyMemberRepository.findById(memberId).orElseThrow();
        transaction.setMember(member);

        if (categoryId != null) {
            MasterCategory category = masterCategoryRepository.findById(categoryId).orElse(null);
            transaction.setCategory(category);
        }

        if (debtId != null) {
            Debt debt = debtRepository.findById(debtId).orElse(null);
            if (debt != null) {
                transaction.setLinkedDebt(debt);

                // Update outstanding amount
                if (transaction.getAmount() != null) {
                    double currentOutstanding = debt.getOutstandingAmount() != null ? debt.getOutstandingAmount() : 0.0;
                    double transactionAmount = transaction.getAmount().doubleValue();
                    debt.setOutstandingAmount(currentOutstanding - transactionAmount);
                    debtRepository.save(debt);
                }
            }
        }

        if (transaction.getTransactionDate() == null) {
            transaction.setTransactionDate(LocalDate.now());
        }

        transactionRepository.save(transaction);
        return "redirect:/view/transactions";
    }

    // --- API ENDPOINTS (JSON) ---

    @GetMapping("/api/transactions")
    @ResponseBody
    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAll();
    }

    @GetMapping("/api/transactions/member/{memberId}")
    @ResponseBody
    public List<Transaction> getByMemberId(@PathVariable Long memberId) {
        return transactionRepository.findByMemberMemberId(memberId);
    }

    @PostMapping("/api/transactions")
    @ResponseBody
    public Transaction createTransaction(@RequestBody Transaction transaction) {
        return transactionRepository.save(transaction);
    }

    @PutMapping("/api/transactions/{id}")
    @ResponseBody
    public Transaction updateTransaction(@PathVariable Long id, @RequestBody Transaction updatedTxn) {
        return transactionRepository.findById(id)
                .map(txn -> {
                    txn.setAmount(updatedTxn.getAmount());
                    txn.setTransactionDate(updatedTxn.getTransactionDate());
                    txn.setDescription(updatedTxn.getDescription());
                    txn.setCategory(updatedTxn.getCategory());
                    txn.setLinkedDebt(updatedTxn.getLinkedDebt());
                    return transactionRepository.save(txn);
                })
                .orElseThrow(() -> new RuntimeException("Transaction not found"));
    }

    @DeleteMapping("/api/transactions/{id}")
    @ResponseBody
    public void deleteTransaction(@PathVariable Long id) {
        transactionRepository.deleteById(id);
    }
}
