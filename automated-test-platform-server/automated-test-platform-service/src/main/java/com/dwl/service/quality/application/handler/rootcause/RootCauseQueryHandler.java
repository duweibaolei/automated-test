package com.dwl.service.quality.application.handler.rootcause;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.dao.quality.mapper.AiRootCauseMapper;
import com.dwl.dao.quality.mapper.ReportExecutionRelationMapper;
import com.dwl.dao.quality.mapper.TestReportMapper;
import com.dwl.model.domain.quality.entity.AiRootCause;
import com.dwl.model.domain.quality.entity.ReportExecutionRelation;
import com.dwl.service.quality.application.query.RootCauseQuery;
import com.dwl.service.quality.application.vo.RootCauseVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

import static com.dwl.common.constant.common.DaoConstant.LIMIT_ONE;

/**
 * AI 根因分析查询处理器
 * <p>
 * CQRS 读操作；校验报告与执行关联后返回该执行记录最新的 AI 分析结果
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        AI 根因分析查询处理器
        
        CQRS 读操作；校验报告与执行关联后返回该执行记录最新的 AI 分析结果
        """)
public class RootCauseQueryHandler {

    private final TestReportMapper testReportMapper;
    private final ReportExecutionRelationMapper reportExecutionRelationMapper;
    private final AiRootCauseMapper aiRootCauseMapper;

    /**
     * 处理根因查询
     *
     * @param query 根因查询
     * @return 分析结果，尚未分析返回 null
     */
    public RootCauseVO handle(RootCauseQuery query) {
        if (Objects.isNull(testReportMapper.selectById(query.getReportId()))) {
            throw new BusinessException(ErrorCode.REPORT_NOT_FOUND);
        }
        boolean inReport = reportExecutionRelationMapper.exists(
                new LambdaQueryWrapper<ReportExecutionRelation>()
                        .eq(ReportExecutionRelation::getReportId, query.getReportId())
                        .eq(ReportExecutionRelation::getExecutionId, query.getExecutionId()));
        if (!inReport) {
            throw new BusinessException(ErrorCode.REPORT_EXECUTION_NOT_FOUND);
        }
        AiRootCause analysis = aiRootCauseMapper.selectOne(new LambdaQueryWrapper<AiRootCause>()
                .eq(AiRootCause::getExecutionId, query.getExecutionId())
                .orderByDesc(AiRootCause::getId)
                .last(LIMIT_ONE));
        if (Objects.isNull(analysis)) {
            return null;
        }
        return BeanCopyUtils.copy(analysis, RootCauseVO.class);
    }
}
