package com.finance.demo.controller;

import com.finance.demo.entity.MasterCategory;
import com.finance.demo.entity.User;
import com.finance.demo.repository.MasterCategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpSession;

import java.util.List;

@Controller
public class MasterCategoryController {

    @Autowired
    private MasterCategoryRepository categoryRepository;

    // --- VIEW ENDPOINTS ---

    // --- VIEW ENDPOINTS ---

    @GetMapping("/view/categories")
    public String viewCategories(Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        // Fetch system (null user) + user specific categories
        List<MasterCategory> categories = categoryRepository.findByUser_UserIdOrUserIsNull(user.getUserId());

        model.addAttribute("categories", categories);
        model.addAttribute("newCategory", new MasterCategory());
        return "categories";
    }

    @PostMapping("/view/categories/add")
    public String addCategory(@ModelAttribute MasterCategory category, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        category.setUser(user);

        // Check for duplicates within user's scope (or system scope if we care, but
        // allowing user override is fine)
        if (categoryRepository.existsByCategoryNameAndUser(category.getCategoryName(), user)) {
            return "redirect:/view/categories";
        }

        categoryRepository.save(category);
        return "redirect:/view/categories";
    }

    @Autowired
    private com.finance.demo.repository.TransactionRepository transactionRepository;

    @GetMapping("/view/categories/edit/{id}")
    public String showEditCategoryForm(@PathVariable Integer id, Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        MasterCategory category = categoryRepository.findById(id)
                .filter(c -> c.getUser() != null && c.getUser().getUserId().equals(user.getUserId()))
                .orElseThrow(() -> new IllegalArgumentException("Invalid or unauthorized category Id:" + id));

        model.addAttribute("category", category);
        return "edit-category";
    }

    @PostMapping("/view/categories/edit/{id}")
    public String updateCategory(@PathVariable Integer id, @ModelAttribute MasterCategory category,
            HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        MasterCategory existing = categoryRepository.findById(id)
                .filter(c -> c.getUser() != null && c.getUser().getUserId().equals(user.getUserId()))
                .orElseThrow(() -> new RuntimeException("Unauthorized update"));

        existing.setCategoryName(category.getCategoryName());
        existing.setType(category.getType());

        categoryRepository.save(existing);
        return "redirect:/view/categories";
    }

    @GetMapping("/view/categories/delete/{id}")
    public String deleteCategoryView(@PathVariable Integer id, HttpSession session,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null)
            return "redirect:/";

        MasterCategory category = categoryRepository.findById(id).orElse(null);

        // Only allow deleting if it exists AND belongs to the user (not system)
        if (category != null && category.getUser() != null && category.getUser().getUserId().equals(user.getUserId())) {
            // Block deletion if used by transactions (of this user, logically, but FK
            // constraints matter)
            List<com.finance.demo.entity.Transaction> transactions = transactionRepository.findByCategoryCategoryId(id);
            if (!transactions.isEmpty()) {
                redirectAttributes.addAttribute("error", "Cannot delete category used in transactions.");
                return "redirect:/view/categories";
            }
            categoryRepository.deleteById(id);
        }

        return "redirect:/view/categories";
    }

    // --- API ENDPOINTS (JSON) ---

    @GetMapping("/api/categories")
    @ResponseBody
    public ResponseEntity<List<MasterCategory>> getAll(@RequestParam(required = false) Long userId) {
        List<MasterCategory> categories = (userId == null)
                ? categoryRepository.findByUser_UserIdIsNull()
                : categoryRepository.findByUser_UserIdOrUserIsNull(userId);
        return ResponseEntity.ok(categories);
    }

    @PostMapping("/api/categories")
    @ResponseBody
    public ResponseEntity<MasterCategory> create(@RequestBody MasterCategory category) {
        MasterCategory saved = categoryRepository.save(category);
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/api/categories/{id}")
    @ResponseBody
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        if (categoryRepository.existsById(id)) {
            categoryRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
