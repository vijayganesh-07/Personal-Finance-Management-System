package com.finance.demo.controller;

import com.finance.demo.entity.FamilyMember;
import com.finance.demo.entity.User;
import com.finance.demo.repository.FamilyMemberRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpSession;

import java.util.List;

@Controller
public class FamilyMemberController {

    @Autowired
    private FamilyMemberRepository familyMemberRepository;

    // --- VIEW ENDPOINTS ---

    @GetMapping("/view/family-members")
    public String viewFamilyMembers(Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        List<FamilyMember> members = familyMemberRepository.findByUser(user);
        model.addAttribute("familyMembers", members);
        return "family-members";
    }

    @GetMapping("/view/family-members/edit/{id}")
    public String showEditFamilyMemberForm(@PathVariable Long id, Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        FamilyMember member = familyMemberRepository.findById(id)
                .filter(m -> m.getUser().getUserId().equals(user.getUserId()))
                .orElseThrow(() -> new IllegalArgumentException("Invalid or unauthorized member Id:" + id));

        model.addAttribute("member", member);
        return "edit-family-member";
    }

    @PostMapping("/view/family-members/edit/{id}")
    public String updateFamilyMemberView(@PathVariable Long id, @ModelAttribute FamilyMember member,
            HttpSession session) {

        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        FamilyMember existing = familyMemberRepository.findById(id)
                .filter(m -> m.getUser().getUserId().equals(user.getUserId()))
                .orElseThrow(() -> new RuntimeException("Unauthorized update"));

        existing.setName(member.getName());
        existing.setRelationship(member.getRelationship());
        existing.setBaseMonthlyIncome(member.getBaseMonthlyIncome());

        familyMemberRepository.save(existing);
        return "redirect:/view/family-members";
    }

    @Autowired
    private com.finance.demo.repository.TransactionRepository transactionRepository;

    @Autowired
    private com.finance.demo.repository.DebtRepository debtRepository;

    @Autowired
    private com.finance.demo.repository.FixedDepositRepository fixedDepositRepository;

    @GetMapping("/view/family-members/delete/{id}")
    public String deleteFamilyMember(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/";
        }

        FamilyMember member = familyMemberRepository.findById(id).orElse(null);
        if (member != null && member.getUser().getUserId().equals(user.getUserId())) {

            // Check dependencies
            if (!transactionRepository.findByMemberMemberId(id).isEmpty()) {
                return "redirect:/view/family-members?error=has_transactions";
            }
            if (!debtRepository.findByMemberMemberId(id).isEmpty()) {
                return "redirect:/view/family-members?error=has_debts";
            }
            if (!fixedDepositRepository.findByMemberMemberId(id).isEmpty()) {
                return "redirect:/view/family-members?error=has_deposits";
            }

            familyMemberRepository.delete(member);
        }
        return "redirect:/view/family-members";
    }

    @PostMapping("/view/family-members/add")
    public String addFamilyMember(@ModelAttribute FamilyMember member, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        if (familyMemberRepository.existsByNameAndUser(member.getName(), user)) {
            // Should add flash attribute for error msg, but for now just redirect
            return "redirect:/view/family-members";
        }

        member.setUser(user);
        familyMemberRepository.save(member);
        return "redirect:/view/family-members";
    }

    // --- API ENDPOINTS (JSON) ---

    @GetMapping("/api/family-members")
    @ResponseBody
    public ResponseEntity<List<FamilyMember>> getAllMembers() {
        return ResponseEntity.ok(familyMemberRepository.findAll());
    }

    @GetMapping("/api/family-members/user/{userId}")
    @ResponseBody
    public ResponseEntity<List<FamilyMember>> getByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(familyMemberRepository.findByUserUserId(userId));
    }

    @PostMapping("/api/family-members")
    @ResponseBody
    public ResponseEntity<FamilyMember> create(@RequestBody FamilyMember member) {
        return ResponseEntity.ok(familyMemberRepository.save(member));
    }

    @PutMapping("/api/family-members/{id}")
    @ResponseBody
    public ResponseEntity<FamilyMember> update(@PathVariable Long id, @RequestBody FamilyMember updated) {
        return familyMemberRepository.findById(id)
                .map(member -> {
                    member.setName(updated.getName());
                    member.setRelationship(updated.getRelationship());
                    member.setBaseMonthlyIncome(updated.getBaseMonthlyIncome());
                    return ResponseEntity.ok(familyMemberRepository.save(member));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/api/family-members/{id}")
    @ResponseBody
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (familyMemberRepository.existsById(id)) {
            familyMemberRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
