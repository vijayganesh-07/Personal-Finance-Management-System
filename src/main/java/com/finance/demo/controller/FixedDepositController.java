package com.finance.demo.controller;

import com.finance.demo.entity.FixedDeposit;
import com.finance.demo.entity.FamilyMember;
import com.finance.demo.entity.User;
import com.finance.demo.repository.FixedDepositRepository;
import com.finance.demo.repository.FamilyMemberRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/view/deposits")
public class FixedDepositController {

    @Autowired
    private FixedDepositRepository fdRepository;

    @Autowired
    private FamilyMemberRepository familyMemberRepository;

    @GetMapping
    public String viewDeposits(Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/";
        }

        // Fetch FDs for user's members
        // Warning: This assumes findAll returns all, then filtered.
        // Better: Repository method findByMember_User(user)
        List<FixedDeposit> deposits = fdRepository.findAll().stream()
                .filter(fd -> fd.getMember().getUser().getUserId().equals(user.getUserId()))
                .collect(Collectors.toList());

        List<FamilyMember> members = familyMemberRepository.findByUser(user);

        // Stats calculation removed as per UI request

        model.addAttribute("deposits", deposits);
        model.addAttribute("members", members);
        model.addAttribute("newDeposit", new FixedDeposit());
        // model.addAttribute("totalDeposited", totalDeposited);
        // model.addAttribute("totalMaturity", totalMaturity);

        return "deposits";
    }

    @PostMapping("/add")
    public String addDeposit(@ModelAttribute FixedDeposit deposit,
            @RequestParam Long memberId,
            HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/";
        }

        FamilyMember member = familyMemberRepository.findById(memberId).orElseThrow();
        if (!member.getUser().getUserId().equals(user.getUserId())) {
            throw new RuntimeException("Unauthorized");
        }

        deposit.setMember(member);
        deposit.setStatus(FixedDeposit.FDStatus.ACTIVE);

        // Auto-calculate maturity
        calculateMaturityAmount(deposit);

        fdRepository.save(deposit);
        return "redirect:/view/deposits";
    }

    @GetMapping("/edit/{id}")
    public String editDeposit(@PathVariable Long id, Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/";
        }

        FixedDeposit fd = fdRepository.findById(id).orElseThrow();
        if (!fd.getMember().getUser().getUserId().equals(user.getUserId())) {
            return "redirect:/view/deposits";
        }

        model.addAttribute("deposit", fd);
        model.addAttribute("members", familyMemberRepository.findByUser(user));
        return "edit-deposit";
    }

    @PostMapping("/edit/{id}")
    public String updateDeposit(@PathVariable Long id, @ModelAttribute FixedDeposit updatedFd,
            @RequestParam Long memberId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/";
        }

        FixedDeposit existing = fdRepository.findById(id).orElseThrow();
        if (!existing.getMember().getUser().getUserId().equals(user.getUserId())) {
            throw new RuntimeException("Unauthorized");
        }

        FamilyMember member = familyMemberRepository.findById(memberId).orElseThrow();
        if (!member.getUser().getUserId().equals(user.getUserId())) {
            throw new RuntimeException("Unauthorized Member");
        }

        existing.setMember(member);
        existing.setBankName(updatedFd.getBankName());
        // existing.setAccountHolderName(updatedFd.getAccountHolderName()); // Removed:
        // Linked to Member
        existing.setPrincipalAmount(updatedFd.getPrincipalAmount());
        existing.setInterestRate(updatedFd.getInterestRate());
        existing.setMaturityDate(updatedFd.getMaturityDate());
        existing.setStartDate(updatedFd.getStartDate());

        // Recalculate maturity
        calculateMaturityAmount(existing);

        fdRepository.save(existing);
        return "redirect:/view/deposits";
    }

    private void calculateMaturityAmount(FixedDeposit fd) {
        if (fd.getPrincipalAmount() != null && fd.getInterestRate() != null && fd.getStartDate() != null
                && fd.getMaturityDate() != null) {
            // Simple Interest Calculation: A = P(1 + rt)
            // t = days / 365
            long days = java.time.temporal.ChronoUnit.DAYS.between(fd.getStartDate(), fd.getMaturityDate());
            if (days > 0) {
                double t = days / 365.0;
                double r = fd.getInterestRate().doubleValue() / 100.0;
                double maturity = fd.getPrincipalAmount().doubleValue() * (1 + (r * t));
                fd.setMaturityAmount(BigDecimal.valueOf(maturity).setScale(2, java.math.RoundingMode.HALF_UP));
            } else {
                fd.setMaturityAmount(fd.getPrincipalAmount());
            }
        }
    }

    @GetMapping("/delete/{id}")
    public String deleteDeposit(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/";
        }

        FixedDeposit fd = fdRepository.findById(id).orElse(null);
        if (fd != null && fd.getMember().getUser().getUserId().equals(user.getUserId())) {
            fdRepository.delete(fd);
        }
        return "redirect:/view/deposits";
    }
}
