package com.dwl.service.system.application.handler.environment;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.system.mapper.environment.EnvironmentMapper;
import com.dwl.model.domain.system.aggregate.Environment;
import com.dwl.service.system.application.query.environment.EnvironmentPageQuery;
import com.dwl.service.system.application.vo.environment.EnvironmentVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 环境分页查询处理器
 * <p>
 * CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
 * 读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
 *
 * @Author ByDWL
 */
@Schema(description = """
        环境分页查询处理器
        
        CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
        读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class EnvironmentPageQueryHandler {

    private final EnvironmentMapper environmentMapper;

    /**
     * 处理环境分页查询
     *
     * @param query 环境分页查询
     * @return 分页环境列表
     */
    public PageResult<EnvironmentVO> handle(EnvironmentPageQuery query) {
        LambdaQueryWrapper<Environment> wrapper = new LambdaQueryWrapper<Environment>()
                .like(StringUtils.isNotNull(query.getEnvCode()), Environment::getEnvCode, query.getEnvCode())
                .like(StringUtils.isNotNull(query.getEnvName()), Environment::getEnvName, query.getEnvName())
                .eq(Objects.nonNull(query.getStatus()), Environment::getStatus, query.getStatus())
                .orderByDesc(Environment::getCreatedAt);

        return PageQueryExecutor.execute(environmentMapper, query, wrapper, EnvironmentVO::from);
    }
}
