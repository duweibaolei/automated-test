package com.dwl.service.execution.application.handler.debug;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.dao.execution.mapper.debug.DebugSessionMapper;
import com.dwl.model.domain.execution.aggregate.DebugSession;
import com.dwl.service.execution.application.query.DebugSessionDetailQuery;
import com.dwl.service.execution.application.vo.debug.DebugSessionDetailVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.DEBUG_SESSION_NOT_FOUND_MESSAGE;

/**
 * 单步调试会话详情查询处理器
 * <p>
 * CQRS 读操作，直接读取会话记录并返回 VO，不做跨聚合校验；截图字段原样返回
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        单步调试会话详情查询处理器
        
        CQRS 读操作，直接读取会话记录并返回 VO，不做跨聚合校验；截图字段原样返回
        """)
public class DebugSessionDetailQueryHandler {

    private final DebugSessionMapper debugSessionMapper;

    /**
     * 处理单步调试会话详情查询
     *
     * @param query 单步调试会话详情查询
     * @return 会话详情
     */
    public DebugSessionDetailVO handle(DebugSessionDetailQuery query) {
        DebugSession session = debugSessionMapper.selectById(query.getSessionId());
        if (Objects.isNull(session)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, DEBUG_SESSION_NOT_FOUND_MESSAGE);
        }
        return BeanCopyUtils.copy(session, DebugSessionDetailVO.class);
    }
}
