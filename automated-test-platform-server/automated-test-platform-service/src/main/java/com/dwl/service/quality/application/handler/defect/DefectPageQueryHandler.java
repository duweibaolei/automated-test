package com.dwl.service.quality.application.handler.defect;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.quality.mapper.DefectRecordMapper;
import com.dwl.model.domain.quality.aggregate.DefectRecord;
import com.dwl.model.domain.quality.port.ReportSourcePort;
import com.dwl.service.quality.application.assembler.ReportVoAssembler;
import com.dwl.service.quality.application.query.DefectPageQuery;
import com.dwl.service.quality.application.vo.DefectVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 缺陷分页查询处理器
 * <p>
 * CQRS 读操作；按报告、状态与严重等级筛选，用例编号经报告数据源端口补充
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        缺陷分页查询处理器
        
        CQRS 读操作；按报告、状态与严重等级筛选，用例编号经报告数据源端口补充
        """)
public class DefectPageQueryHandler {

    private final DefectRecordMapper defectRecordMapper;
    private final ReportSourcePort reportSourcePort;

    /**
     * 处理缺陷分页查询
     *
     * @param query 缺陷分页查询
     * @return 分页结果
     */
    public PageResult<DefectVO> handle(DefectPageQuery query) {
        LambdaQueryWrapper<DefectRecord> wrapper = new LambdaQueryWrapper<DefectRecord>()
                .eq(Objects.nonNull(query.getReportId()), DefectRecord::getReportId, query.getReportId())
                .eq(StringUtils.isNotNull(query.getStatus()), DefectRecord::getStatus, query.getStatus())
                .eq(StringUtils.isNotNull(query.getSeverity()), DefectRecord::getSeverity, query.getSeverity())
                .orderByDesc(DefectRecord::getCreatedAt);

        return PageQueryExecutor.executeBatch(query,
                page -> defectRecordMapper.selectPage(page, wrapper), this::assembleVos);
    }

    /**
     * 批量补充用例编号并组装缺陷视图
     *
     * @param records 当页缺陷记录
     * @return 缺陷视图列表
     */
    private List<DefectVO> assembleVos(List<DefectRecord> records) {
        List<Long> caseIds = records.stream().map(DefectRecord::getCaseId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, String> caseNos = reportSourcePort.findCaseNos(caseIds);
        return records.stream()
                .map(defect -> ReportVoAssembler.toVO(defect, caseNos.get(defect.getCaseId())))
                .toList();
    }
}
