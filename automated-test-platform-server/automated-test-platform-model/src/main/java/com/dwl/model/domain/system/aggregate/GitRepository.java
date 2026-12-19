package com.dwl.model.domain.system.aggregate;


import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.StatusAggregateRoot;
import com.dwl.common.enums.EnableStatus;
import com.dwl.common.enums.system.CredentialType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * Git 仓库配置聚合根
 * <p>
 * 系统管理域的聚合根，封装 Git 仓库配置的业务规则，
 * 管理代码仓库的连接信息、认证方式和 Webhook 配置
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_repository")
@Schema(description = """
        Git 仓库配置聚合根
        
        系统管理域的聚合根，封装 Git 仓库配置的业务规则，
        管理代码仓库的连接信息、认证方式和 Webhook 配置
        """)
public class GitRepository extends StatusAggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库名称
     */
    @Schema(description = "仓库名称",
            example = "automated-test-platform-service")
    private String repoName;

    /**
     * 仓库地址
     */
    @Schema(description = "仓库地址",
            example = "git@github.com:example/automated-test-platform.git")
    private String repoUrl;

    /**
     * 默认分支
     */
    @Schema(description = "默认分支",
            example = "dev")
    private String branchDefault;

    /**
     * 认证方式
     */
    @Schema(description = "认证方式",
            example = "ssh",
            implementation = CredentialType.class)
    private String credentialType;

    /**
     * 认证密钥（加密存储）
     */
    @Schema(description = "认证密钥（加密存储）")
    @ToString.Exclude
    private String credentialKey;

    /**
     * Webhook 回调地址
     */
    @Schema(description = "Webhook 回调地址")
    private String webhookUrl;

    /**
     * Webhook 签名密钥
     */
    @Schema(description = "Webhook 签名密钥")
    @ToString.Exclude
    private String webhookSecret;

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建 Git 仓库配置
     *
     * @param repoName       仓库名称
     * @param repoUrl        仓库地址
     * @param branchDefault  默认分支
     * @param credentialType 认证方式
     * @param credentialKey  认证密钥
     * @return 新 Git 仓库配置
     * @throws IllegalArgumentException 当认证方式不合法时
     */
    public static GitRepository create(String repoName, String repoUrl, String branchDefault,
                                       String credentialType, String credentialKey) {
        // 验证认证方式是否合法
        if (!CredentialType.exists(credentialType)) {
            throw new IllegalArgumentException("无效的凭证类型：" + credentialType);
        }

        return GitRepository.builder()
                .repoName(repoName)
                .repoUrl(repoUrl)
                .branchDefault(branchDefault)
                .credentialType(credentialType)
                .credentialKey(credentialKey)
                .status(EnableStatus.ENABLED.getValue())
                .build();
    }

    /**
     * 更新仓库配置
     *
     * @param repoName      仓库名称
     * @param repoUrl       仓库地址
     * @param branchDefault 默认分支
     */
    public void update(String repoName, String repoUrl, String branchDefault) {
        this.repoName = repoName;
        this.repoUrl = repoUrl;
        this.branchDefault = branchDefault;
    }

    /**
     * 更新认证信息
     *
     * @param credentialType 认证方式
     * @param credentialKey  认证密钥
     * @throws IllegalArgumentException 当认证方式不合法时
     */
    public void updateCredential(String credentialType, String credentialKey) {
        // 验证认证方式是否合法
        if (!CredentialType.exists(credentialType)) {
            throw new IllegalArgumentException("无效的凭证类型：" + credentialType);
        }
        this.credentialType = credentialType;
        this.credentialKey = credentialKey;
    }

    /**
     * 配置 Webhook
     *
     * @param webhookUrl    Webhook 回调地址
     * @param webhookSecret Webhook 签名密钥
     */
    public void configureWebhook(String webhookUrl, String webhookSecret) {
        this.webhookUrl = webhookUrl;
        this.webhookSecret = webhookSecret;
    }
}
