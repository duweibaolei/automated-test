package com.dwl.service.system.application.service.envvariable;

import com.dwl.dao.common.crypto.EnvVariableCipher;
import com.dwl.model.domain.system.aggregate.EnvVariable;
import com.dwl.model.domain.system.repository.EnvVariableRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 历史明文敏感变量一次性迁移
 * <p>
 * 仅在 `atp.security.migrate-plaintext=true` 时启用：扫描 `is_secret=1` 且值不带 v1: 前缀的行，
 * 逐条重新加密后保存，幂等可重复执行。未配置任何密钥时加密直通，迁移等价空操作并告警。
 * 加密不可逆，回滚只能从迁移前的备份表恢复
 *
 * @Author ByDWL
 */
@Schema(description = """
        历史明文敏感变量一次性迁移
        
        仅在 `atp.security.migrate-plaintext=true` 时启用：扫描 `is_secret=1` 且值不带 v1: 前缀的行，逐条重新加密后保存，幂等可重复执行。未配置任何密钥时加密直通，迁移等价空操作并告警。
        加密不可逆，回滚只能从迁移前的备份表恢复
        """)
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "atp.security.migrate-plaintext", havingValue = "true")
public class EnvVariableEncryptionMigration implements ApplicationRunner {

    /** 协作依赖：{@link EnvVariableRepository} */
    private final EnvVariableRepository envVariableRepository;
    /** 协作依赖：{@link EnvVariableCipher} */
    private final EnvVariableCipher envVariableCipher;

    /**
     * 启动时执行一次明文迁移
     *
     * @param args 应用参数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(ApplicationArguments args) {
        List<EnvVariable> plaintextVariables = envVariableRepository.findPlaintextSecrets();
        if (plaintextVariables.isEmpty()) {
            log.info("没有需要迁移的历史明文敏感变量");
            return;
        }
        int migrated = 0;
        for (EnvVariable variable : plaintextVariables) {
            String encrypted = envVariableCipher.encrypt(variable.getVarValue());
            if (Objects.isNull(encrypted) || encrypted.equals(variable.getVarValue())) {
                log.warn("密钥未配置，跳过历史明文迁移：id={}", variable.getId());
                continue;
            }
            variable.setVarValue(encrypted);
            envVariableRepository.save(variable);
            migrated++;
        }
        log.info("历史明文敏感变量迁移完成：total={}，migrated={}",
                plaintextVariables.size(), migrated);
    }
}
