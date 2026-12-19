package com.dwl.model.domain.system.repository;


import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.system.aggregate.Environment;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 环境配置仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层 EnvironmentRepositoryImpl，仓储
 * 只操作 Environment 聚合根，负责聚合根的持久化和检索。
 *
 * @Author ByDWL
 */
@Schema(description = """
        环境配置仓储接口
        
        定义在领域层，实现在基础设施层 EnvironmentRepositoryImpl，仓储
        只操作 Environment 聚合根，负责聚合根的持久化和检索。
        """)
public interface EnvironmentRepository extends Repository<Environment, Long> {

    /**
     * 根据环境编码查找环境配置
     *
     * @param envCode 环境编码
     * @return 环境聚合根，未找到则为空
     */
    Environment findByEnvCode(String envCode);

    /**
     * 判断环境编码是否存在
     *
     * @param envCode 环境编码
     * @return 存在返回 true
     */
    boolean existsByEnvCode(String envCode);
}
