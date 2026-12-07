package com.plusoneclub.repository;

import com.plusoneclub.model.TemplateImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 團購範本預設菜單圖片資料存取介面。
 */
public interface TemplateImageRepository extends JpaRepository<TemplateImage, UUID> {

    List<TemplateImage> findByTemplateIdOrderByDisplayOrderAscCreatedAtAsc(UUID templateId);

    List<TemplateImage> findByTemplateIdInOrderByDisplayOrderAscCreatedAtAsc(Collection<UUID> templateIds);

    Optional<TemplateImage> findByIdAndTemplateId(UUID id, UUID templateId);

    int countByTemplateId(UUID templateId);

    @Query("SELECT COALESCE(MAX(i.displayOrder), -1) FROM TemplateImage i WHERE i.template.id = :templateId")
    int findMaxDisplayOrderByTemplateId(@Param("templateId") UUID templateId);

    void deleteByTemplateId(UUID templateId);
}
