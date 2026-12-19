package com.dwl.service.system.application.handler.environment;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.system.mapper.environment.EnvironmentMapper;
import com.dwl.model.domain.system.aggregate.Environment;
import com.dwl.service.system.application.query.environment.EnvironmentDetailQuery;
import com.dwl.service.system.application.vo.environment.EnvironmentVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 环境详情查询处理器
 * <p>
 * CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
 * 读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
 *
 * @Author ByDWL
 */
@Schema(description = """
        环境详情查询处理器
        
        CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
        读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class EnvironmentDetailQueryHandler {

    private final EnvironmentMapper environmentMapper;

    /**
     * 处理环境详情查询
     *
     * @param query 环境详情查询
     * @return 环境详情 VO
     */
    public EnvironmentVO handle(EnvironmentDetailQuery query) {
        // 1. 查询环境配置
        Environment environment = environmentMapper.selectById(query.getEnvId());
        if (Objects.isNull(environment)) {
            throw new BusinessException(ErrorCode.ENV_NOT_FOUND);
        }

        // 2. 组装 VO
        return EnvironmentVO.from(environment);
    }
}
