package com.finance.demo.config;

import com.finance.demo.entity.MasterCategory;
import com.finance.demo.repository.MasterCategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private MasterCategoryRepository categoryRepository;

    @Override
    public void run(String... args) throws Exception {
        seedCategory("Salary", "INCOME");
        seedCategory("Business", "INCOME");
        seedCategory("Rent", "EXPENSE");
        seedCategory("Food", "EXPENSE");
        seedCategory("Utilities", "EXPENSE");
        seedCategory("Transport", "EXPENSE");
        seedCategory("Entertainment", "EXPENSE");
        seedCategory("Health", "EXPENSE");
        seedCategory("Education", "EXPENSE");
    }

    private void seedCategory(String name, String typeStr) {
        if (!categoryRepository.existsByCategoryNameAndUserIsNull(name)) {
            MasterCategory category = new MasterCategory();
            category.setCategoryName(name);
            category.setType(MasterCategory.Type.valueOf(typeStr));
            category.setUser(null);
            categoryRepository.save(category);
            System.out.println("Seeded Category: " + name);
        }
    }
}
