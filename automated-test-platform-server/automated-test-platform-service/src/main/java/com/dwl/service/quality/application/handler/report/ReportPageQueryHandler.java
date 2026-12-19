package com.dwl.service.quality.application.handler.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.quality.mapper.TestReportMapper;
import com.dwl.model.domain.quality.aggregate.TestReport;
import com.dwl.model.domain.quality.port.ReportSourcePort;
import com.dwl.service.quality.application.assembler.ReportVoAssembler;
import com.dwl.service.quality.application.query.ReportPageQuery;
import com.dwl.service.quality.application.vo.TestReportVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 测试报告分页查询处理器
 * <p>
 * CQRS 读操作；报告按编号关键字与类型/状态筛选，任务名称经报告数据源端口补充
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        测试报告分页查询处理器
        
        CQRS 读操作；报告按编号关键字与类型/状态筛选，任务名称经报告数据源端口补充
        """)
public class ReportPageQueryHandler {

    private final TestReportMapper testReportMapper;
    private final ReportSourcePort reportSourcePort;

    /**
     * 处理报告分页查询
     *
     * @param query 报告分页查询
     * @return 分页结果
     */
    public PageResult<TestReportVO> handle(ReportPageQuery query) {
        LambdaQueryWrapper<TestReport> wrapper = new LambdaQueryWrapper<TestReport>()
                .eq(Objects.nonNull(query.getTaskId()), TestReport::getTaskId, query.getTaskId())
                .like(StringUtils.isNotNull(query.getKeyword()), TestReport::getReportNo, query.getKeyword())
                .eq(StringUtils.isNotNull(query.getReportType()), TestReport::getReportType, query.getReportType())
                .eq(StringUtils.isNotNull(query.getStatus()), TestReport::getStatus, query.getStatus())
                .orderByDesc(TestReport::getCreatedAt)
                .orderByDesc(TestReport::getId);

        return PageQueryExecutor.executeBatch(query,
                page -> testReportMapper.selectPage(page, wrapper), this::assembleVos);
    }

    /**
     * 批量补充任务名称并组装报告视图
     *
     * @param records 当页报告记录
     * @return 报告视图列表
     */
    private List<TestReportVO> assembleVos(List<TestReport> records) {
        List<Long> taskIds = records.stream().map(TestReport::getTaskId).distinct().toList();
        Map<Long, String> taskNames = reportSourcePort.findTaskNames(taskIds);
        return records.stream()
                .map(report -> ReportVoAssembler.toVO(report, taskNames.get(report.getTaskId())))
                .toList();
    }
}
