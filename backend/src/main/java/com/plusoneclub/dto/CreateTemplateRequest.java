package com.plusoneclub.dto;

import com.plusoneclub.model.ActivityCategory;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 建立或更新團購範本請求 DTO，對應 OpenAPI CreateTemplateRequest。
 */
public record CreateTemplateRequest(
        @NotBlank(message = "範本名稱不可為空")
        @Size(max = 80, message = "範本名稱長度不可超過 80 字")
        String name,

        @NotBlank(message = "預設活動標題不可為空")
        @Size(max = 100, message = "預設活動標題長度不可超過 100 字")
        String title,

        @NotNull(message = "活動分類不可為空")
        ActivityCategory category,

        @Size(max = 1000, message = "活動說明最多 1000 字")
        String description,

        @Min(value = 1, message = "預設名額上限至少須為 1")
        Integer defaultMaxCapacity
) {
}
