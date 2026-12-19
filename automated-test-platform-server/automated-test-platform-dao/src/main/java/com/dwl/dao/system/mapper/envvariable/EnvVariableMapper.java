package com.dwl.dao.system.mapper.envvariable;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.aggregate.EnvVariable;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 环境变量 Mapper 接口
 * <p>
 * 唯一键 uk_env_key 不含 is_delete，已逻辑删除的变量仍占用（环境、变量键）
 * 重新创建同名变量时必须复活原行，不能直接插入
 *
 * @Author ByDWL
 */
@Mapper
@Schema(description = """
        环境变量 Mapper 接口
        
        唯一键 uk_env_key 不含 is_delete，已逻辑删除的变量仍占用（环境、变量键）
        重新创建同名变量时必须复活原行，不能直接插入
        """)
public interface EnvVariableMapper extends BaseMapper<EnvVariable> {

    /**
     * 查询同作用域下已逻辑删除的变量 ID
     * 自定义 SQL 不会被逻辑删除拦截，用于创建时识别可复活的行。
     *
     * @param envId  环境 ID，为空表示全局
     * @param varKey 变量键
     * @return 已删除变量 ID，没有则返回 null
     */
    @Select("""
        SELECT ID
        FROM env_variable
        WHERE IS_DELETE = 1
            AND VAR_KEY = #{varKey}
            AND COALESCE(ENV_ID, 0) = COALESCE(#{envId}, 0)
        LIMIT 1
        """)
    Long selectDeletedIdByEnvIdAndKey(@Param("envId") Long envId, @Param("varKey") String varKey);

    /**
     * 复活已逻辑删除的变量并覆盖为新建内容
     *
     * @param id          变量 ID
     * @param varValue    变量值
     * @param description 描述
     * @param isSecret    是否敏感变量
     * @return 影响行数
     */
    @Update("""
        UPDATE env_variable
        SET IS_DELETE = 0,
            VAR_VALUE = #{varValue},
            DESCRIPTION = #{description},
            IS_SECRET = #{isSecret},
            UPDATED_AT = CURRENT_TIMESTAMP
        WHERE ID = #{id}
            AND IS_DELETE = 1
        """)
    int reviveDeletedById(@Param("id") Long id, @Param("varValue") String varValue, @Param("description") String description, @Param("isSecret") Boolean isSecret);

    /**
     * 查询仍以明文保存的敏感变量
     * 用于一次性迁移历史明文：只取 `is_secret=1` 且不带 v1: 前缀的行，返回的 var_value
     * 保持存储原值，由调用方重新加密。
     *
     * @return 明文敏感变量列表
     */
    @Select("""
        SELECT *
        FROM env_variable
        WHERE IS_DELETE = 0
            AND IS_SECRET = 1
            AND VAR_VALUE NOT LIKE 'v1:%'
        ORDER BY ID
        """)
    List<EnvVariable> selectPlaintextSecrets();
}
