package com.finance.demo.controller;

import com.finance.demo.entity.User;
import com.finance.demo.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpSession;

import java.util.List;
import java.util.Optional;

@Controller
public class UserController {

    @Autowired
    private UserRepository userRepository;

    // Landing Page (Login)
    @GetMapping("/")
    public String index() {
        return "index";
    }

    // Sign Up Page
    @GetMapping("/signup-view")
    public String signupPage(Model model) {
        if (!model.containsAttribute("newUser")) {
            model.addAttribute("newUser", new User());
        }
        return "signup";
    }

    @Autowired
    private com.finance.demo.repository.TransactionRepository transactionRepository; // Add Repo

    @Autowired
    private com.finance.demo.repository.DebtRepository debtRepository;

    @Autowired
    private com.finance.demo.repository.FixedDepositRepository fixedDepositRepository;

    @Autowired
    private com.finance.demo.repository.FamilyMemberRepository familyMemberRepository;

    // Dashboard (Protected by "Login")
    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/";
        }

        // Calculate Stats
        List<com.finance.demo.entity.Transaction> transactions = transactionRepository.findByUser(user);

        double totalIncome = transactions.stream()
                .filter(t -> t.getCategory() != null && "INCOME".equals(t.getCategory().getType().name()))
                .mapToDouble(t -> t.getAmount().doubleValue())
                .sum();

        double totalExpense = transactions.stream()
                .filter(t -> t.getCategory() != null && "EXPENSE".equals(t.getCategory().getType().name()))
                .mapToDouble(t -> t.getAmount().doubleValue())
                .sum();

        // Calculate Current Month Expenses
        java.time.LocalDate now = java.time.LocalDate.now();
        double currentMonthExpense = transactions.stream()
                .filter(t -> t.getCategory() != null && "EXPENSE".equals(t.getCategory().getType().name()))
                .filter(t -> t.getTransactionDate().getMonth() == now.getMonth()
                        && t.getTransactionDate().getYear() == now.getYear())
                .mapToDouble(t -> t.getAmount().doubleValue())
                .sum();

        // Add Base Income from Family Members
        List<com.finance.demo.entity.FamilyMember> members = familyMemberRepository.findByUser(user);
        double totalBaseIncome = members.stream()
                .mapToDouble(m -> m.getBaseMonthlyIncome() != null ? m.getBaseMonthlyIncome().doubleValue() : 0.0)
                .sum();
        totalIncome += totalBaseIncome;

        double totalDebt = debtRepository.findByUser(user).stream()
                .filter(d -> com.finance.demo.entity.Debt.Status.ACTIVE.equals(d.getStatus()))
                .mapToDouble(d -> d.getOutstandingAmount() != null ? d.getOutstandingAmount().doubleValue() : 0.0)
                .sum();

        // Calculate Total Deposits
        double totalDeposited = 0.0;
        if (fixedDepositRepository != null) {
            // Retrieve all FDs for user's members (reusing 'members' list)
            for (com.finance.demo.entity.FamilyMember m : members) {
                totalDeposited += fixedDepositRepository.findByMemberMemberId(m.getMemberId()).stream()
                        .mapToDouble(
                                fd -> fd.getPrincipalAmount() != null ? fd.getPrincipalAmount().doubleValue() : 0.0)
                        .sum();
            }
        }

        model.addAttribute("totalIncome", totalIncome);
        model.addAttribute("totalExpense", totalExpense);
        model.addAttribute("currentMonthExpense", currentMonthExpense);
        // Net Savings removed from UI
        model.addAttribute("totalDebt", totalDebt);
        model.addAttribute("totalDeposited", totalDeposited);
        model.addAttribute("user", user);

        // Calculate Expense Breakdown for Chart
        java.util.Map<String, Double> expenseMap = transactions.stream()
                .filter(t -> t.getCategory() != null && "EXPENSE".equals(t.getCategory().getType().name()))
                .collect(java.util.stream.Collectors.groupingBy(
                        t -> t.getCategory().getCategoryName(),
                        java.util.stream.Collectors.summingDouble(t -> t.getAmount().doubleValue())));

        model.addAttribute("expenseCategories", expenseMap.keySet());
        model.addAttribute("expenseValues", expenseMap.values());

        // --- NEW AGGREGATIONS FOR ADVANCED CHARTS ---

        // 1. Expenses by Member
        java.util.Map<String, Double> expensesByMember = transactions.stream()
                .filter(t -> t.getCategory() != null && "EXPENSE".equals(t.getCategory().getType().name()))
                .collect(java.util.stream.Collectors.groupingBy(
                        t -> t.getMember().getName(),
                        java.util.stream.Collectors.summingDouble(t -> t.getAmount().doubleValue())));
        model.addAttribute("expensesByMemberKeys", expensesByMember.keySet());
        model.addAttribute("expensesByMemberValues", expensesByMember.values());

        // 2. Deposits by Bank & Member
        List<com.finance.demo.entity.FixedDeposit> allDeposits = new java.util.ArrayList<>();
        if (fixedDepositRepository != null) {
            for (com.finance.demo.entity.FamilyMember m : members) {
                allDeposits.addAll(fixedDepositRepository.findByMemberMemberId(m.getMemberId()));
            }
        }

        java.util.Map<String, Double> depositsByBank = allDeposits.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        fd -> fd.getBankName(),
                        java.util.stream.Collectors.summingDouble(fd -> fd.getPrincipalAmount().doubleValue())));
        model.addAttribute("depositsByBankKeys", depositsByBank.keySet());
        model.addAttribute("depositsByBankValues", depositsByBank.values());

        java.util.Map<String, Double> depositsByMember = allDeposits.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        fd -> fd.getMember().getName(),
                        java.util.stream.Collectors.summingDouble(fd -> fd.getPrincipalAmount().doubleValue())));
        model.addAttribute("depositsByMemberKeys", depositsByMember.keySet());
        model.addAttribute("depositsByMemberValues", depositsByMember.values());

        // 3. Debts by Lender & Member
        List<com.finance.demo.entity.Debt> allDebts = debtRepository.findByUser(user).stream()
                .filter(d -> com.finance.demo.entity.Debt.Status.ACTIVE.equals(d.getStatus()))
                .collect(java.util.stream.Collectors.toList());

        java.util.Map<String, Double> debtsByLender = allDebts.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        d -> d.getLenderName(),
                        java.util.stream.Collectors.summingDouble(
                                d -> d.getOutstandingAmount() != null ? d.getOutstandingAmount().doubleValue() : 0.0)));
        model.addAttribute("debtsByLenderKeys", debtsByLender.keySet());
        model.addAttribute("debtsByLenderValues", debtsByLender.values());

        java.util.Map<String, Double> debtsByMember = allDebts.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        d -> d.getMember().getName(),
                        java.util.stream.Collectors.summingDouble(
                                d -> d.getOutstandingAmount() != null ? d.getOutstandingAmount().doubleValue() : 0.0)));
        model.addAttribute("debtsByMemberKeys", debtsByMember.keySet());
        model.addAttribute("debtsByMemberValues", debtsByMember.values());

        // 4. Income by Member (Base Income + Income Transactions)
        java.util.Map<String, Double> incomeByMember = new java.util.HashMap<>();
        for (com.finance.demo.entity.FamilyMember m : members) {
            double memberIncome = m.getBaseMonthlyIncome() != null ? m.getBaseMonthlyIncome().doubleValue() : 0.0;

            double memberTxnIncome = transactions.stream()
                    .filter(t -> t.getMember().getMemberId().equals(m.getMemberId())
                            && t.getCategory() != null
                            && "INCOME".equals(t.getCategory().getType().name()))
                    .mapToDouble(t -> t.getAmount().doubleValue())
                    .sum();

            double total = memberIncome + memberTxnIncome;
            if (total > 0) {
                incomeByMember.put(m.getName(), total);
            }
        }
        model.addAttribute("incomeByMemberKeys", incomeByMember.keySet());
        model.addAttribute("incomeByMemberValues", incomeByMember.values());

        // 5. Income by Source (Salary vs Transaction Categories)
        java.util.Map<String, Double> incomeBySource = new java.util.HashMap<>();

        // A. Salary (Base Income of all members)
        double totalSalary = members.stream()
                .mapToDouble(m -> m.getBaseMonthlyIncome() != null ? m.getBaseMonthlyIncome().doubleValue() : 0.0)
                .sum();
        if (totalSalary > 0) {
            incomeBySource.put("Salary", totalSalary);
        }

        // B. Other Income Sources (Transactions)
        java.util.Map<String, Double> otherIncomeSources = transactions.stream()
                .filter(t -> t.getCategory() != null && "INCOME".equals(t.getCategory().getType().name()))
                .collect(java.util.stream.Collectors.groupingBy(
                        t -> t.getCategory().getCategoryName(),
                        java.util.stream.Collectors.summingDouble(t -> t.getAmount().doubleValue())));

        incomeBySource.putAll(otherIncomeSources);

        model.addAttribute("incomeBySourceKeys", incomeBySource.keySet());
        model.addAttribute("incomeBySourceValues", incomeBySource.values());

        return "dashboard";
    }

    @PostMapping("/signin")
    public String handleLogin(@RequestParam String email, @RequestParam String password, HttpSession session) {
        Optional<User> userOpt = userRepository.findByEmail(email);

        if (userOpt.isPresent()) {
            User user = userOpt.get();
            // Simple password check
            if (password.equals(user.getPasswordHash())) {
                session.setAttribute("user", user);
                return "redirect:/dashboard";
            }
        }
        return "redirect:/?error";
    }

    @PostMapping("/signup")
    public String handleSignup(@ModelAttribute User user) {
        // Check if email exists
        if (userRepository.findByEmail(user.getEmail()).isPresent()) {
            return "redirect:/signup-view?error=email_exists";
        }
        userRepository.save(user);
        return "redirect:/?created=true";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/?logout";
    }

    // --- API ENDPOINTS (JSON) ---
    // Note: Converted to use @ResponseBody since class is @Controller

    @GetMapping("/api/users")
    @ResponseBody
    public ResponseEntity<List<User>> getAll() {
        return ResponseEntity.ok(userRepository.findAll());
    }

    @PostMapping("/api/users")
    @ResponseBody
    public ResponseEntity<User> create(@RequestBody User user) {
        return ResponseEntity.ok(userRepository.save(user));
    }

    @GetMapping("/api/users/{id}")
    @ResponseBody
    public ResponseEntity<User> getById(@PathVariable Long id) {
        return userRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/api/users/{id}")
    @ResponseBody
    public ResponseEntity<User> update(@PathVariable Long id, @RequestBody User updated) {
        return userRepository.findById(id)
                .map(user -> {
                    user.setEmail(updated.getEmail());
                    user.setPasswordHash(updated.getPasswordHash());
                    user.setFullName(updated.getFullName());
                    user.setPhoneNumber(updated.getPhoneNumber());
                    return ResponseEntity.ok(userRepository.save(user));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/api/users/{id}")
    @ResponseBody
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (userRepository.existsById(id)) {
            userRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
