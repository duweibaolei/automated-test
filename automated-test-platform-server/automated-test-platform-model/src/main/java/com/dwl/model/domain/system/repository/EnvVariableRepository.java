package com.dwl.model.domain.system.repository;


import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.system.aggregate.EnvVariable;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 环境变量仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层 EnvVariableRepositoryImpl，仓储只操作 EnvVariable 聚合根。
 *
 * @Author ByDWL
 */
@Schema(description = """
        环境变量仓储接口
        
        定义在领域层，实现在基础设施层 EnvVariableRepositoryImpl，仓储只操作 EnvVariable 聚合根。
        """)
public interface EnvVariableRepository extends Repository<EnvVariable, Long> {

    /**
     * 判断环境内变量键是否存在，envId 为空表示全局变量
     *
     * @param envId  环境 ID
     * @param varKey 变量键
     * @return 存在返回 true
     */
    boolean existsByEnvIdAndKey(Long envId, String varKey);

    /**
     * 判断除指定 ID 外环境内变量键是否存在
     *
     * @param envId     环境 ID
     * @param varKey    变量键
     * @param excludeId 排除的变量 ID
     * @return 存在返回 true
     */
    boolean existsByEnvIdAndKeyExcludingId(Long envId, String varKey, Long excludeId);

    /**
     * 复活同作用域下已逻辑删除的变量并覆盖为传入聚合的内容
     * 唯一键 uk_env_key 不含 is_delete，重建同名变量只能复活原行
     *
     * @param envId       环境 ID，为空表示全局
     * @param varKey      变量键
     * @param varValue    变量值
     * @param description 描述
     * @param isSecret    是否敏感变量
     * @return 复活后的变量 ID，没有可复活的已删除行时返回 null
     */
    Long reviveDeleted(Long envId, String varKey, String varValue,
                       String description, Boolean isSecret);

    /**
     * 查询仍以明文保存的敏感变量
     * 用于历史明文一次性迁移：只返回 is_secret=1 且不带 v1: 前缀的行，值保持存储原文，
     * 由调用方重新加密后保存
     *
     * @return 明文敏感变量列表
     */
    List<EnvVariable> findPlaintextSecrets();
}
