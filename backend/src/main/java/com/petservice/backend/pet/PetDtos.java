package com.petservice.backend.pet;

import jakarta.validation.constraints.*;

public final class PetDtos {
    private PetDtos() {}

    public record Request(
            @NotBlank(message = "宠物昵称不能为空")
            @Size(max = 80, message = "昵称不能超过 80 个字符")
            String name,

            @NotBlank(message = "请选择宠物类型")
            @Size(max = 40, message = "类型不能超过 40 个字符")
            String species,

            @Size(max = 80, message = "品种不能超过 80 个字符")
            String breed,

            @Min(value = 0, message = "年龄不能小于 0")
            @Max(value = 50, message = "年龄不能超过 50 岁")
            Integer ageYears,

            @Min(value = 0, message = "月龄不能小于 0")
            @Max(value = 11, message = "月龄范围为 0-11 个月")
            Integer ageMonths,

            @Size(max = 30, message = "体重不能超过 30 个字符")
            String weight,

            @Size(max = 20, message = "性别不能超过 20 个字符")
            String gender,

            Boolean sterilized,

            @Size(max = 500, message = "护理备注不能超过 500 个字符")
            String notes
    ) {}

    public record Response(
            Long id,
            String name,
            String species,
            String breed,
            Integer ageYears,
            Integer ageMonths,
            String weight,
            String gender,
            boolean sterilized,
            String notes
    ) {}
}
