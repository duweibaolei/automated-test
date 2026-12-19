package com.dwl.dao.system.infrastructure.repository;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.common.crypto.EnvVariableCipher;
import com.dwl.dao.system.mapper.envvariable.EnvVariableMapper;
import com.dwl.model.domain.system.aggregate.EnvVariable;
import com.dwl.model.domain.system.repository.EnvVariableRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 环境变量仓储实现
 * <p>
 * 基础设施层，实现领域层的 EnvVariableRepository。
 *
 * @Author ByDWL
 */
@Repository
@RequiredArgsConstructor
@Schema(description = """
        环境变量仓储实现
        
        基础设施层，实现领域层的 EnvVariableRepository。
        """)
public class EnvVariableRepositoryImpl implements EnvVariableRepository {

    private final EnvVariableMapper envVariableMapper;
    private final EnvVariableCipher envVariableCipher;

    /**
     * 根据 ID 查找环境变量
     *
     * @param id 变量 ID
     * @return 环境变量，未找到返回 null
     */
    @Override
    public EnvVariable findById(Long id) {
        return decrypt(envVariableMapper.selectById(id));
    }

    /**
     * 查询全部环境变量（按更新时间倒序）
     *
     * @return 环境变量列表
     */
    @Override
    public List<EnvVariable> findAll() {
        List<EnvVariable> variables = envVariableMapper.selectList(new LambdaQueryWrapper<EnvVariable>()
                .orderByDesc(EnvVariable::getUpdatedAt)
                .orderByDesc(EnvVariable::getId));
        variables.forEach(this::decrypt);
        return variables;
    }

    /**
     * 保存环境变量（ID 为空则新增，否则更新）
     * 敏感变量写库前加密，保存后恢复内存中的明文，避免调用方感知密文
     *
     * @param envVariable 环境变量聚合根
     * @return 保存后的环境变量
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public EnvVariable save(EnvVariable envVariable) {
        String plainValue = envVariable.getVarValue();
        // 仅当敏感变量当前不是密文时才加密，避免重复加密叠加前缀
        if (Boolean.TRUE.equals(envVariable.getIsSecret()) && !envVariableCipher.isEncrypted(plainValue)) {
            envVariable.setVarValue(envVariableCipher.encrypt(plainValue));
        }
        try {
            if (!envVariableMapper.insertOrUpdate(envVariable)) {
                throw new BusinessException(ErrorCode.ENV_VARIABLE_NOT_FOUND);
            }
        } finally {
            envVariable.setVarValue(plainValue);
        }
        return envVariable;
    }

    /**
     * 根据 ID 删除环境变量
     *
     * @param id 变量 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        if (envVariableMapper.deleteById(id) == 0) {
            throw new BusinessException(ErrorCode.ENV_VARIABLE_NOT_FOUND);
        }
    }

    /**
     * 判断环境变量是否存在
     *
     * @param id 变量 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return Objects.nonNull(envVariableMapper.selectById(id));
    }

    /**
     * 判断环境内变量键是否存在，envId 为空表示全局变量
     *
     * @param envId  环境 ID
     * @param varKey 变量键
     * @return 存在返回 true
     */
    @Override
    public boolean existsByEnvIdAndKey(Long envId, String varKey) {
        return envVariableMapper.exists(keyWrapper(envId, varKey));
    }

    /**
     * 判断除指定 ID 外环境内变量键是否存在
     *
     * @param envId     环境 ID
     * @param varKey    变量键
     * @param excludeId 排除的变量 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsByEnvIdAndKeyExcludingId(Long envId, String varKey, Long excludeId) {
        return envVariableMapper.exists(keyWrapper(envId, varKey).ne(EnvVariable::getId, excludeId));
    }

    /**
     * 构建环境与变量键的查询条件，null 环境按全局处理
     *
     * @param envId  环境 ID
     * @param varKey 变量键
     * @return 查询条件
     */
    private LambdaQueryWrapper<EnvVariable> keyWrapper(Long envId, String varKey) {
        LambdaQueryWrapper<EnvVariable> wrapper = new LambdaQueryWrapper<EnvVariable>()
                .eq(EnvVariable::getVarKey, varKey);
        if (Objects.isNull(envId)) {
            wrapper.isNull(EnvVariable::getEnvId);
        } else {
            wrapper.eq(EnvVariable::getEnvId, envId);
        }
        return wrapper;
    }

    /**
     * 复活同作用域下已逻辑删除的变量并覆盖为新建内容
     *
     * @param envId       环境 ID，为空表示全局
     * @param varKey      变量键
     * @param varValue    变量值
     * @param description 描述
     * @param isSecret    是否敏感变量
     * @return 复活后的变量 ID，没有可复活的已删除行时返回 null
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public Long reviveDeleted(Long envId, String varKey, String varValue,
                              String description, Boolean isSecret) {
        Long deletedId = envVariableMapper.selectDeletedIdByEnvIdAndKey(envId, varKey);
        if (Objects.isNull(deletedId)) {
            return null;
        }
        // 非敏感变量或已是密文则原样存储，避免重复加密叠加前缀
        String storedValue = Boolean.TRUE.equals(isSecret) && !envVariableCipher.isEncrypted(varValue)
                ? envVariableCipher.encrypt(varValue) : varValue;
        envVariableMapper.reviveDeletedById(deletedId, storedValue, description,
                Boolean.TRUE.equals(isSecret));
        return deletedId;
    }

    /**
     * 查询仍以明文保存的敏感变量
     *
     * @return 明文敏感变量列表
     */
    @Override
    public List<EnvVariable> findPlaintextSecrets() {
        return envVariableMapper.selectPlaintextSecrets();
    }

    /**
     * 解密存储的变量值
     *
     * @param variable 环境变量，可为 null
     * @return 解密后的环境变量
     */
    private EnvVariable decrypt(EnvVariable variable) {
        if (Objects.nonNull(variable)) {
            variable.setVarValue(envVariableCipher.decrypt(variable.getVarValue()));
        }
        return variable;
    }
}
