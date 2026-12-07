package com.plusoneclub.repository;

import com.plusoneclub.model.Activity;
import com.plusoneclub.model.ActivityCategory;
import com.plusoneclub.model.ActivityStatus;
import com.plusoneclub.model.Registration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * RegistrationRepository 於 H2（PostgreSQL 相容模式）下的 JPA Entity 與查詢驗證測試。
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:plusoneclub_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class RegistrationRepositoryTest {

    @Autowired
    private ActivityRepository activityRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    @Test
    void h2PostgresqlMode_persistsEntitiesAndAggregatesQuantities() {
        Instant now = Instant.parse("2026-12-07T14:00:00Z");

        Activity activity = new Activity();
        activity.setTitle("週五下午茶：五十嵐");
        activity.setCategory(ActivityCategory.DRINKS);
        activity.setDescription("14:30 結單，請備註甜度冰塊");
        activity.setHostName("小明");
        activity.setHostCode("H3K8M1");
        activity.setMaxCapacity(10);
        activity.setDeadline(now.plusSeconds(3600));
        activity.setStatus(ActivityStatus.OPEN);
        activity.setCreatedAt(now);
        activity.setUpdatedAt(now);
        Activity savedActivity = activityRepository.saveAndFlush(activity);

        Registration r1 = new Registration();
        r1.setActivity(savedActivity);
        r1.setParticipantName("小華");
        r1.setQuantity(2);
        r1.setNote("四季春微糖去冰");
        r1.setConfirmed(true);
        r1.setCancelCode("A7B9C2");
        r1.setCreatedAt(now.plusSeconds(10));

        Registration r2 = new Registration();
        r2.setActivity(savedActivity);
        r2.setParticipantName("小美");
        r2.setQuantity(3);
        r2.setConfirmed(false);
        r2.setCancelCode("B8C1D3");
        r2.setCreatedAt(now.plusSeconds(20));

        registrationRepository.saveAllAndFlush(List.of(r1, r2));

        List<Registration> ordered = registrationRepository
                .findByActivityIdOrderByCreatedAtAsc(savedActivity.getId());
        int total = registrationRepository.sumQuantityByActivityId(savedActivity.getId());
        List<Object[]> grouped = registrationRepository
                .sumQuantityByActivityIds(List.of(savedActivity.getId()));

        assertThat(ordered).extracting(Registration::getParticipantName)
                .containsExactly("小華", "小美");
        assertThat(total).isEqualTo(5);
        assertThat(grouped).hasSize(1);
        assertThat(((Number) grouped.get(0)[1]).intValue()).isEqualTo(5);
    }
}
