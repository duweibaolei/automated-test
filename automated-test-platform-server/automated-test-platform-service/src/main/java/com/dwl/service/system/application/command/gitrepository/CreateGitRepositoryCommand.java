package com.dwl.service.system.application.command.gitrepository;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.system.aggregate.GitRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 创建 Git 仓库配置命令
 * <p>
 * 仓库名称、仓库地址、默认分支、认证方式和认证密钥为必填项
 * Webhook 地址与签名密钥为选填项
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = GitRepository.class, includeSuperclass = false)
@Schema(description = """
        创建 Git 仓库配置命令
        
        仓库名称、仓库地址、默认分支、认证方式和认证密钥为必填项
        Webhook 地址与签名密钥为选填项
        """)
public class CreateGitRepositoryCommand extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;
}
