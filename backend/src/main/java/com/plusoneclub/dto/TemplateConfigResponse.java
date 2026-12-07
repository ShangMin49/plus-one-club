package com.plusoneclub.dto;

import com.plusoneclub.model.TemplateCreationMode;

/**
 * 範本建立權限模式設定回應 DTO，對應 OpenAPI TemplateConfigResponse。
 */
public record TemplateConfigResponse(
        TemplateCreationMode creationMode
) {
}
