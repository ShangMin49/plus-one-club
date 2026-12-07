package com.plusoneclub.repository;

import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityImage;
import com.plusoneclub.model.ActivityStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ActivityImageRepository 於 H2（PostgreSQL 相容模式）下的 JPA Entity 與查詢驗證測試。
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:plusoneclub_img_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ActivityImageRepositoryTest {

    @Autowired
    private ActivityRepository activityRepository;

    @Autowired
    private ActivityImageRepository activityImageRepository;

    @Test
    void h2PostgresqlMode_persistsAndQueriesActivityImages() {
        Instant now = Instant.parse("2026-12-07T14:00:00Z");

        Activity activity = new Activity();
        activity.setTitle("五十嵐下午茶");
        activity.setCategory(ActivityCategory.DRINKS);
        activity.setHostName("小明");
        activity.setHostCode("H3K8M1");
        activity.setStatus(ActivityStatus.OPEN);
        activity.setCreatedAt(now);
        activity.setUpdatedAt(now);
        Activity savedActivity = activityRepository.saveAndFlush(activity);

        assertThat(activityImageRepository.findMaxDisplayOrderByActivityId(savedActivity.getId()))
                .isEqualTo(-1);

        ActivityImage img1 = new ActivityImage();
        img1.setActivity(savedActivity);
        img1.setOriginalFilename("menu-1.jpg");
        img1.setContentType("image/jpeg");
        img1.setFileSize(1024L);
        img1.setStorageFilename("uuid-1.jpg");
        img1.setDisplayOrder(0);
        img1.setCreatedAt(now);

        ActivityImage img2 = new ActivityImage();
        img2.setActivity(savedActivity);
        img2.setOriginalFilename("menu-2.png");
        img2.setContentType("image/png");
        img2.setFileSize(2048L);
        img2.setStorageFilename("uuid-2.png");
        img2.setDisplayOrder(1);
        img2.setCreatedAt(now.plusSeconds(5));

        activityImageRepository.saveAllAndFlush(List.of(img2, img1));

        List<ActivityImage> ordered = activityImageRepository
                .findByActivityIdOrderByDisplayOrderAscCreatedAtAsc(savedActivity.getId());
        assertThat(ordered).extracting(ActivityImage::getOriginalFilename)
                .containsExactly("menu-1.jpg", "menu-2.png");
        assertThat(activityImageRepository.countByActivityId(savedActivity.getId())).isEqualTo(2);
        assertThat(activityImageRepository.findMaxDisplayOrderByActivityId(savedActivity.getId())).isEqualTo(1);

        List<Object[]> counts = activityImageRepository.countByActivityIds(List.of(savedActivity.getId()));
        assertThat(counts).hasSize(1);
        assertThat(((Number) counts.get(0)[1]).intValue()).isEqualTo(2);
    }
}
