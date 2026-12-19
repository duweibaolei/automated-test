package com.dwl.dao.system.infrastructure.repository;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.system.mapper.environment.EnvironmentMapper;
import com.dwl.model.domain.system.aggregate.Environment;
import com.dwl.model.domain.system.repository.EnvironmentRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 环境配置仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 EnvironmentRepository 接口。
 *
 * @Author ByDWL
 */
@Repository
@RequiredArgsConstructor
@Schema(description = """
        环境配置仓储实现
        
        基础设施层，实现领域层定义的 EnvironmentRepository 接口。
        """)
public class EnvironmentRepositoryImpl implements EnvironmentRepository {

    private final EnvironmentMapper environmentMapper;

    /**
     * 根据 ID 查找环境配置
     *
     * @param id 环境 ID
     * @return 环境对象，未找到返回 null
     */
    @Override
    public Environment findById(Long id) {
        return environmentMapper.selectById(id);
    }

    /**
     * 根据环境编码查找环境配置
     *
     * @param envCode 环境编码
     * @return 环境可选值
     */
    @Override
    public Environment findByEnvCode(String envCode) {
        LambdaQueryWrapper<Environment> wrapper = new LambdaQueryWrapper<Environment>()
                .eq(Environment::getEnvCode, envCode);
        return environmentMapper.selectOne(wrapper);
    }

    /**
     * 判断环境编码是否存在
     *
     * @param envCode 环境编码
     * @return 存在返回 true
     */
    @Override
    public boolean existsByEnvCode(String envCode) {
        LambdaQueryWrapper<Environment> wrapper = new LambdaQueryWrapper<Environment>()
                .eq(Environment::getEnvCode, envCode);
        return environmentMapper.exists(wrapper);
    }

    /**
     * 查询所有环境配置（按创建时间倒序）
     *
     * @return 环境对象列表
     */
    @Override
    public List<Environment> findAll() {
        LambdaQueryWrapper<Environment> wrapper = new LambdaQueryWrapper<Environment>()
                .orderByDesc(Environment::getCreatedAt);
        return environmentMapper.selectList(wrapper);
    }

    /**
     * 保存环境配置（ID 为空则新增，否则更新）
     *
     * @param environment 环境聚合根
     * @return 保存的环境聚合根
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Environment save(Environment environment) {
        environmentMapper.insertOrUpdate(environment);
        return environment;
    }

    /**
     * 根据 ID 删除环境配置（逻辑删除）
     *
     * @param id 环境 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        environmentMapper.deleteById(id);
    }

    /**
     * 判断环境配置是否存在
     *
     * @param id 环境 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return Objects.nonNull(environmentMapper.selectById(id));
    }

}
