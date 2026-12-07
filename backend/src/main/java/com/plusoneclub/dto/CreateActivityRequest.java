package com.plusoneclub.dto;

import com.plusoneclub.model.ActivityCategory;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

/**
 * 建立新活動請求 DTO，對應 OpenAPI CreateActivityRequest。
 */
public record CreateActivityRequest(
        @NotBlank(message = "活動標題不可為空")
        @Size(max = 100, message = "活動標題長度不可超過 100 字")
        String title,

        @NotNull(message = "活動分類不可為空")
        ActivityCategory category,

        @Size(max = 1000, message = "活動說明最多 1000 字")
        String description,

        @NotBlank(message = "團主暱稱不可為空")
        @Size(max = 50, message = "團主暱稱長度不可超過 50 字")
        String hostName,

        @Min(value = 1, message = "名額上限至少須為 1")
        Integer maxCapacity,

        Instant deadline,

        UUID templateId,

        Boolean forceCreate
) {

    public CreateActivityRequest(
            String title,
            ActivityCategory category,
            String description,
            String hostName,
            Integer maxCapacity,
            Instant deadline) {
        this(title, category, description, hostName, maxCapacity, deadline, null, false);
    }
}
