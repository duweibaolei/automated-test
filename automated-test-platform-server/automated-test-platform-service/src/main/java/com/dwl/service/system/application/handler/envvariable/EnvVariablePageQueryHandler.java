package com.dwl.service.system.application.handler.envvariable;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.system.mapper.envvariable.EnvVariableMapper;
import com.dwl.model.domain.system.aggregate.EnvVariable;
import com.dwl.service.system.application.query.envvariable.EnvVariablePageQuery;
import com.dwl.service.system.application.vo.envvariable.EnvVariableVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 环境变量分页查询处理器
 * <p>
 * CQRS 读操作，直接查库组装 VO; 敏感变量的值统一脱敏为 ******
 *
 * @Author ByDWL
 */
@Schema(description = """
        环境变量分页查询处理器
        
        CQRS 读操作，直接查库组装 VO; 敏感变量的值统一脱敏为 ******
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class EnvVariablePageQueryHandler {

    private final EnvVariableMapper envVariableMapper;

    /**
     * 处理环境变量分页查询
     *
     * @param query 环境变量分页查询
     * @return 分页环境变量列表
     */
    public PageResult<EnvVariableVO> handle(EnvVariablePageQuery query) {
        LambdaQueryWrapper<EnvVariable> wrapper = new LambdaQueryWrapper<EnvVariable>()
                .eq(Objects.nonNull(query.getEnvId()), EnvVariable::getEnvId, query.getEnvId())
                .isNull(Boolean.TRUE.equals(query.getGlobalOnly()), EnvVariable::getEnvId)
                .like(StringUtils.isNotNull(query.getVarKey()), EnvVariable::getVarKey, query.getVarKey())
                .orderByAsc(EnvVariable::getEnvId)
                .orderByAsc(EnvVariable::getVarKey);

        return PageQueryExecutor.execute(envVariableMapper, query, wrapper, EnvVariableVO::from);
    }
}
