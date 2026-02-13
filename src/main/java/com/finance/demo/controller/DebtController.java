package com.finance.demo.controller;

import com.finance.demo.entity.Debt;
import com.finance.demo.entity.FamilyMember;
import com.finance.demo.repository.DebtRepository;
import com.finance.demo.repository.FamilyMemberRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import com.finance.demo.entity.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class DebtController {

    @Autowired
    private DebtRepository debtRepository;

    @Autowired
    private FamilyMemberRepository familyMemberRepository;

    // --- VIEW ENDPOINTS ---

    @GetMapping("/view/debts")
    public String viewDebts(Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        List<Debt> debts = debtRepository.findByUser(user);
        List<FamilyMember> members = familyMemberRepository.findByUser(user);

        model.addAttribute("debts", debts);
        model.addAttribute("members", members);
        model.addAttribute("newDebt", new Debt());

        return "debts";
    }

    @GetMapping("/view/debts/edit/{id}")
    public String showEditDebtForm(@PathVariable Long id, Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        Debt debt = debtRepository.findById(id)
                .filter(d -> d.getUser().getUserId().equals(user.getUserId()))
                .orElseThrow(() -> new IllegalArgumentException("Invalid or unauthorized debt Id:" + id));

        List<FamilyMember> members = familyMemberRepository.findByUser(user);

        model.addAttribute("debt", debt);
        model.addAttribute("members", members);

        return "edit-debt";
    }

    @PostMapping("/view/debts/edit/{id}")
    public String updateDebtView(@PathVariable Long id, @ModelAttribute Debt debt, @RequestParam Long memberId,
            HttpSession session) {

        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        Debt existing = debtRepository.findById(id)
                .filter(d -> d.getUser().getUserId().equals(user.getUserId()))
                .orElseThrow(() -> new RuntimeException("Unauthorized update"));

        FamilyMember member = familyMemberRepository.findById(memberId).orElseThrow();
        if (!member.getUser().getUserId().equals(user.getUserId()))
            throw new RuntimeException("Unauthorized Member");

        existing.setMember(member);
        existing.setLenderType(debt.getLenderType());
        existing.setLenderName(debt.getLenderName());
        existing.setDebtType(debt.getDebtType());
        existing.setPrincipalAmount(debt.getPrincipalAmount());
        existing.setOutstandingAmount(debt.getOutstandingAmount());
        existing.setInterestRate(debt.getInterestRate());
        if (debt.getStartDate() != null) {
            existing.setStartDate(debt.getStartDate());
        }
        existing.setStatus(debt.getStatus());

        debtRepository.save(existing);
        return "redirect:/view/debts";
    }

    @PostMapping("/view/debts/add")
    public String addDebt(@ModelAttribute Debt debt, @RequestParam Long memberId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        FamilyMember member = familyMemberRepository.findById(memberId).orElseThrow();
        if (!member.getUser().getUserId().equals(user.getUserId()))
            throw new RuntimeException("Unauthorized Member");

        debt.setMember(member);
        if (debt.getStartDate() == null) {
            debt.setStartDate(java.time.LocalDate.now());
        }
        debt.setUser(user);
        debt.setOutstandingAmount(debt.getPrincipalAmount()); // Default outstanding to principal
        debt.setStatus(Debt.Status.ACTIVE); // Default status
        debtRepository.save(debt);
        return "redirect:/view/debts";
    }

    // --- API ENDPOINTS (JSON) ---

    @GetMapping("/api/debts")
    @ResponseBody
    public List<Debt> getAllDebts() {
        return debtRepository.findAll();
    }

    @GetMapping("/api/debts/member/{memberId}")
    @ResponseBody
    public List<Debt> getDebtsByMember(@PathVariable Long memberId) {
        return debtRepository.findByMemberMemberId(memberId);
    }

    @PostMapping("/api/debts")
    @ResponseBody
    public Debt createDebt(@RequestBody Debt debt) {
        return debtRepository.save(debt);
    }

    @PutMapping("/api/debts/{id}")
    @ResponseBody
    public Debt updateDebt(@PathVariable Long id, @RequestBody Debt updatedDebt) {
        return debtRepository.findById(id)
                .map(debt -> {
                    debt.setLenderType(updatedDebt.getLenderType());
                    debt.setLenderName(updatedDebt.getLenderName());
                    debt.setLoanAccountNumber(updatedDebt.getLoanAccountNumber());
                    debt.setDebtType(updatedDebt.getDebtType());
                    debt.setPrincipalAmount(updatedDebt.getPrincipalAmount());
                    debt.setInterestRate(updatedDebt.getInterestRate());
                    debt.setOutstandingAmount(updatedDebt.getOutstandingAmount());
                    debt.setEmiAmount(updatedDebt.getEmiAmount());
                    debt.setEmiDateDay(updatedDebt.getEmiDateDay());
                    debt.setStartDate(updatedDebt.getStartDate());
                    debt.setEndDate(updatedDebt.getEndDate());
                    debt.setStatus(updatedDebt.getStatus());
                    debt.setRemarks(updatedDebt.getRemarks());
                    return debtRepository.save(debt);
                })
                .orElseThrow(() -> new RuntimeException("Debt not found"));
    }

    @DeleteMapping("/api/debts/{id}")
    @ResponseBody
    public void deleteDebt(@PathVariable Long id) {
        debtRepository.deleteById(id);
    }
}