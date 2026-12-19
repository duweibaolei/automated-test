package com.dwl.model.domain.system.aggregate;


import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.StatusAggregateRoot;
import com.dwl.common.enums.EnableStatus;
import com.dwl.common.enums.system.EnvCode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 环境配置聚合根
 * <p>
 * 系统管理域的聚合根，封装测试环境的业务规则，
 * 管理测试环境的基础配置信息，比如环境编码、名称、基础 URL 等。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_environment")
@Schema(description = """
        环境配置聚合根
        
        系统管理域的聚合根，封装测试环境的业务规则，
        管理测试环境的基础配置信息，比如环境编码、名称、基础 URL 等。
        """)
public class Environment extends StatusAggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 环境编码
     */
    @Schema(description = "环境编码",
            example = "staging",
            implementation = EnvCode.class)
    private String envCode;

    /**
     * 环境名称
     */
    @Schema(description = "环境名称",
            example = "预发布环境")
    private String envName;

    /**
     * 基础 URL
     */
    @Schema(description = "基础 URL",
            example = "https://www.dwl.com")
    private String baseUrl;

    /**
     * 描述
     */
    @Schema(description = "描述",
            example = "预发布测试环境")
    private String description;

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建环境配置
     *
     * @param envCode     环境编码
     * @param envName     环境名称
     * @param baseUrl     基础 URL
     * @param description 描述
     * @return 新环境配置
     * @throws IllegalArgumentException 当环境编码不合法时
     */
    public static Environment create(String envCode, String envName, String baseUrl,
                                     String description) {
        // 验证环境编码是否合法
        if (!EnvCode.exists(envCode)) {
            throw new IllegalArgumentException("无效的环境代码：" + envCode);
        }

        return Environment.builder()
                .envCode(envCode)
                .envName(envName)
                .baseUrl(baseUrl)
                .description(description)
                .status(EnableStatus.ENABLED.getValue())
                .build();

    }

    /**
     * 更新环境配置
     *
     * @param envName     环境名称
     * @param baseUrl     基础 URL
     * @param description 描述
     */
    public void update(String envName, String baseUrl, String description) {
        this.envName = envName;
        this.baseUrl = baseUrl;
        this.description = description;
    }

    /**
     * 更新环境编码
     *
     * @param newEnvCode 新环境编码
     * @throws IllegalArgumentException 当环境编码不合法时
     */
    public void updateEnvCode(String newEnvCode) {
        if (!EnvCode.exists(newEnvCode)) {
            throw new IllegalArgumentException("无效的环境代码：" + newEnvCode);
        }
        this.envCode = newEnvCode;
    }
}
