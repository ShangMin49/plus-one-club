package com.plusoneclub.repository;

import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * 活動資料存取介面。
 */
public interface ActivityRepository extends JpaRepository<Activity, UUID> {

    List<Activity> findAllByOrderByCreatedAtDesc();

    List<Activity> findByStatusOrderByCreatedAtDesc(ActivityStatus status);

    List<Activity> findByCategoryOrderByCreatedAtDesc(ActivityCategory category);

    List<Activity> findByStatusAndCategoryOrderByCreatedAtDesc(
            ActivityStatus status, ActivityCategory category);
}
