package com.youxu.module.system.controller.admin.user.vo.profile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** 省略字段保持原值，空数组表示显式清空。 */
@Data
public class WorkspacePreferenceVO {
    @Size(max = 128)
    private List<@NotBlank @Size(max = 64) String> favorites;
    @Size(max = 12)
    private List<@NotBlank @Size(max = 64) String> recent;
    @Size(max = 1000)
    private List<@NotNull @Positive Long> stars;
}
