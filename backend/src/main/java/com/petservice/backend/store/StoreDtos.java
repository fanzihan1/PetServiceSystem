package com.petservice.backend.store;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public final class StoreDtos {
    private StoreDtos() {}

    public record Request(
            @NotBlank(message = "门店名称不能为空")
            @Size(max = 120, message = "门店名称不能超过 120 个字符")
            String name,

            @NotBlank(message = "门店地址不能为空")
            @Size(max = 255, message = "门店地址不能超过 255 个字符")
            String address,

            @Size(max = 30, message = "联系电话不能超过 30 个字符")
            String phone,

            @Size(max = 30, message = "距离描述不能超过 30 个字符")
            String distance,

            @DecimalMin(value = "1.0", message = "评分不低于 1.0")
            @DecimalMax(value = "5.0", message = "评分不超过 5.0")
            BigDecimal rating,

            @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d-([01]\\d|2[0-3]):[0-5]\\d$", message = "营业时间格式应如 09:00-19:00")
            String businessHours,

            @NotNull(message = "请设置工位容量")
            @Min(value = 1, message = "工位容量至少为 1")
            @Max(value = 30, message = "工位容量不超过 30")
            Integer capacity,

            Boolean active,

            @Size(max = 80, message = "店长姓名不能超过 80 个字符")
            String managerName,

            @Size(max = 500, message = "门店介绍不能超过 500 个字符")
            String description
    ) {}

    public record Response(
            Long id,
            String name,
            String address,
            String phone,
            String distance,
            BigDecimal rating,
            String slots,
            String businessHours,
            Integer capacity,
            boolean active,
            String managerName,
            String description,
            int todayBookings,
            long reviewCount
    ) {}
}
