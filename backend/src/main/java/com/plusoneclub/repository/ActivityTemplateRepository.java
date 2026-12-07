package com.plusoneclub.repository;

import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * 團購範本資料存取介面。
 */
public interface ActivityTemplateRepository extends JpaRepository<ActivityTemplate, UUID> {

    List<ActivityTemplate> findAllByOrderByCreatedAtDesc();

    List<ActivityTemplate> findByCategoryOrderByCreatedAtDesc(ActivityCategory category);
}
