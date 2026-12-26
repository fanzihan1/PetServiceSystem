package com.petservice.backend.catalog;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public final class CatalogDtos {
    private CatalogDtos() {}

    public record Request(
            @NotBlank(message = "服务名称不能为空")
            @Size(max = 120, message = "服务名称不能超过 120 个字符")
            String name,

            @Size(max = 500, message = "服务说明不能超过 500 个字符")
            String description,

            @Size(max = 80, message = "分类名称不能超过 80 个字符")
            String category,

            @Size(max = 20, message = "主题色格式过长")
            String color,

            Boolean popular,

            @NotNull(message = "请填写服务时长")
            @Min(value = 10, message = "服务时长最少 10 分钟")
            @Max(value = 480, message = "服务时长不能超过 480 分钟")
            Integer durationMinutes,

            @NotNull(message = "请填写服务价格")
            @DecimalMin(value = "0.00", message = "价格不能为负数")
            @DecimalMax(value = "99999.99", message = "价格超出合理范围")
            BigDecimal price,

            Boolean active
    ) {}

    public record Response(
            Long id,
            String name,
            String description,
            String category,
            String color,
            boolean popular,
            Integer durationMinutes,
            BigDecimal price,
            boolean active
    ) {}
}
