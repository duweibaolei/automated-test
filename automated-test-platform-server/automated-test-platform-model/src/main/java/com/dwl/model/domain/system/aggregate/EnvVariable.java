package com.dwl.model.domain.system.aggregate;


import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.util.StringUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.Objects;

/**
 * 环境变量聚合根
 * <p>
 * 测试管理管理域的聚合根，管理各个环境下的变量键值对配置，envId 为 NULL 表示全局变量，
 * 通过 envId 跨域引用系统管理域的 Environment 聚合根。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("env_variable")
@Schema(description = """
        环境变量聚合根
        
        测试管理管理域的聚合根，管理各个环境下的变量键值对配置，envId 为 NULL 表示全局变量，
        通过 envId 跨域引用系统管理域的 Environment 聚合根。
        """)
public class EnvVariable extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 环境 ID
     */
    @Schema(description = "环境 ID",
            example = "1")
    private Long envId;

    /**
     * 变量键
     */
    @Schema(description = "变量键",
            example = "BASE_URL")
    private String varKey;

    /**
     * 变量值
     */
    @Schema(description = "变量值",
            example = "https://www.dwl.com")
    @ToString.Exclude
    private String varValue;

    /**
     * 描述
     */
    @Schema(description = "描述")
    private String description;

    /**
     * 是否敏感变量：0-否 1-是
     */
    @Schema(description = "是否敏感变量：0-否 1-是",
            example = "0")
    private Boolean isSecret;

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建环境变量
     *
     * @param envId       环境 ID
     * @param varKey      变量键
     * @param varValue    变量值
     * @param description 描述
     * @return 新环境变量
     * @throws IllegalArgumentException 当变量键或变量值为空时
     */
    public static EnvVariable create(Long envId, String varKey, String varValue, String description) {
        return create(envId, varKey, varValue, description, Boolean.FALSE);
    }

    /**
     * 工厂方法：创建环境变量（含敏感标识）
     *
     * @param envId       环境 ID
     * @param varKey      变量键
     * @param varValue    变量值
     * @param description 描述
     * @param isSecret    是否敏感变量
     * @return 新环境变量
     * @throws IllegalArgumentException 当变量键或变量值为空时
     */
    public static EnvVariable create(Long envId, String varKey, String varValue,
                                     String description, Boolean isSecret) {
        if (StringUtils.isNullOrEmpty(varKey)) {
            throw new IllegalArgumentException("环境变量键不能为空");
        }
        if (StringUtils.isNullOrEmpty(varValue)) {
            throw new IllegalArgumentException("环境变量值不能为空");
        }
        return EnvVariable.builder()
                .envId(envId).varKey(varKey.trim()).varValue(varValue)
                .description(description)
                .isSecret(Boolean.TRUE.equals(isSecret))
                .build();
    }

    /**
     * 更新变量值
     *
     * @param varValue 变量值
     */
    public void updateValue(String varValue) {
        this.varValue = varValue;
    }

    /**
     * 更新描述
     *
     * @param description 描述
     */
    public void updateDescription(String description) {
        this.description = description;
    }

    /**
     * 变更敏感标识
     *
     * @param isSecret 是否敏感变量，为空则不处理
     */
    public void changeSecret(Boolean isSecret) {
        if (Objects.nonNull(isSecret)) {
            this.isSecret = isSecret;
        }
    }

    /**
     * 判断是否为全局变量
     *
     * @return 是否为全局变量
     */
    public boolean isGlobal() {
        return Objects.isNull(this.envId);
    }
}
