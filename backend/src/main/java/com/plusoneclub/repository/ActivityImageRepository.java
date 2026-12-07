package com.plusoneclub.repository;

import com.plusoneclub.model.ActivityImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 活動菜單圖片資料存取介面。
 */
public interface ActivityImageRepository extends JpaRepository<ActivityImage, UUID> {

    List<ActivityImage> findByActivityIdOrderByDisplayOrderAscCreatedAtAsc(UUID activityId);

    Optional<ActivityImage> findByIdAndActivityId(UUID id, UUID activityId);

    int countByActivityId(UUID activityId);

    @Query("SELECT COALESCE(MAX(i.displayOrder), -1) FROM ActivityImage i WHERE i.activity.id = :activityId")
    int findMaxDisplayOrderByActivityId(@Param("activityId") UUID activityId);

    @Query("SELECT i.activity.id, COUNT(i) FROM ActivityImage i "
            + "WHERE i.activity.id IN :activityIds GROUP BY i.activity.id")
    List<Object[]> countByActivityIds(@Param("activityIds") Collection<UUID> activityIds);
}
