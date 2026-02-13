package com.finance.demo.repository;

import com.finance.demo.entity.MasterCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MasterCategoryRepository extends JpaRepository<MasterCategory, Integer> {

	// Fetch system default categories (userId is NULL)
	List<MasterCategory> findByUser_UserIdIsNull();

	List<MasterCategory> findByUser_UserIdOrUserIsNull(Long userId);

	boolean existsByCategoryNameAndUser(String categoryName, com.finance.demo.entity.User user);

	boolean existsByCategoryNameAndUserIsNull(String categoryName);

}
