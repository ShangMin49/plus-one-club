package com.plusoneclub.repository;

import com.plusoneclub.model.Registration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 報名紀錄資料存取介面。
 */
public interface RegistrationRepository extends JpaRepository<Registration, UUID> {

    List<Registration> findByActivityIdOrderByCreatedAtAsc(UUID activityId);

    Optional<Registration> findByIdAndActivityId(UUID id, UUID activityId);

    @Query("SELECT COALESCE(SUM(r.quantity), 0) FROM Registration r WHERE r.activity.id = :activityId")
    int sumQuantityByActivityId(@Param("activityId") UUID activityId);

    @Query("SELECT r.activity.id, COALESCE(SUM(r.quantity), 0) FROM Registration r "
            + "WHERE r.activity.id IN :activityIds GROUP BY r.activity.id")
    List<Object[]> sumQuantityByActivityIds(@Param("activityIds") Collection<UUID> activityIds);
}
