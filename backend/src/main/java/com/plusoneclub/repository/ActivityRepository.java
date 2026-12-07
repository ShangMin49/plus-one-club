package com.plusoneclub.repository;

import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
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

    @Query("SELECT a FROM Activity a WHERE a.templateId = :templateId "
            + "AND a.status = com.plusoneclub.model.ActivityStatus.OPEN "
            + "AND (a.deadline IS NULL OR a.deadline >= :now) "
            + "ORDER BY a.createdAt DESC")
    List<Activity> findActiveByTemplateId(@Param("templateId") UUID templateId, @Param("now") Instant now);

    @Query("SELECT a FROM Activity a WHERE a.templateId IN :templateIds "
            + "AND a.status = com.plusoneclub.model.ActivityStatus.OPEN "
            + "AND (a.deadline IS NULL OR a.deadline >= :now) "
            + "ORDER BY a.createdAt DESC")
    List<Activity> findActiveByTemplateIds(
            @Param("templateIds") Collection<UUID> templateIds,
            @Param("now") Instant now);

    @Modifying
    @Query("UPDATE Activity a SET a.templateId = NULL WHERE a.templateId = :templateId")
    int clearTemplateId(@Param("templateId") UUID templateId);
}
