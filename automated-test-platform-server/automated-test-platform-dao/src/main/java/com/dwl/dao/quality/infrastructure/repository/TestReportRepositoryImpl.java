package com.dwl.dao.quality.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.quality.mapper.ReportExecutionRelationMapper;
import com.dwl.dao.quality.mapper.TestReportMapper;
import com.dwl.model.domain.quality.aggregate.TestReport;
import com.dwl.model.domain.quality.entity.ReportExecutionRelation;
import com.dwl.model.domain.quality.repository.TestReportRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Objects;

import static com.dwl.common.constant.common.BizNoConstant.*;
import static com.dwl.common.constant.common.DaoConstant.LIMIT_ONE;
import static com.dwl.common.constant.quality.QualityConstant.REPORT_NO_PREFIX;

/**
 * 测试报告仓储实现
 * <p>
 * 基础设施层，实现领域层的 TestReportRepository 接口；保存聚合根时同步写入报告与执行记录关联。
 *
 * @Author ByDWL
 */
@Schema(description = """
        测试报告仓储实现
        
        基础设施层，实现领域层的 TestReportRepository 接口；保存聚合根时同步写入报告与执行记录关联。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class TestReportRepositoryImpl implements TestReportRepository {

    private final TestReportMapper testReportMapper;
    private final ReportExecutionRelationMapper reportExecutionRelationMapper;

    /**
     * 根据 ID 查找报告
     *
     * @param id 报告 ID
     * @return 报告聚合根，未找到返回 null
     */
    @Override
    public TestReport findById(Long id) {
        return testReportMapper.selectById(id);
    }

    /**
     * 保存报告（新增或更新，含新增的执行关联）
     *
     * @param report 报告聚合根
     * @return 保存后的报告
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TestReport save(TestReport report) {
        testReportMapper.insertOrUpdate(report);
        for (ReportExecutionRelation relation : report.getExecutionRelations()) {
            if (Objects.isNull(relation.getId())) {
                relation.setReportId(report.getId());
                reportExecutionRelationMapper.insert(relation);
            }
        }
        return report;
    }

    /**
     * 根据 ID 删除报告（逻辑删除）
     *
     * @param id 报告 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        testReportMapper.deleteById(id);
    }

    /**
     * 判断报告是否存在
     *
     * @param id 报告 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return testReportMapper.exists(new LambdaQueryWrapper<TestReport>().eq(TestReport::getId, id));
    }

    /**
     * 按代表执行记录 ID 查找报告
     *
     * @param executionId 代表执行记录 ID
     * @return 报告聚合根，未找到返回 null
     */
    @Override
    public TestReport findByExecutionId(Long executionId) {
        return testReportMapper.selectOne(new LambdaQueryWrapper<TestReport>()
                .eq(TestReport::getExecutionId, executionId)
                .orderByAsc(TestReport::getId)
                .last(LIMIT_ONE));
    }

    /**
     * 生成下一个报告编号
     *
     * @param reportDate 报告日期
     * @return 形如 RPT-20261116-0001 的报告编号
     */
    @Override
    public String nextReportNo(LocalDate reportDate) {
        String prefix = REPORT_NO_PREFIX + reportDate.format(NO_DATE_FORMATTER) + NO_DATE_SEPARATOR;
        Long maxNumber = testReportMapper.selectMaxReportNoNumber(prefix);
        long nextNumber = (Objects.isNull(maxNumber) ? 0L : maxNumber) + 1L;
        return prefix + String.format(SEQUENCE_FORMAT, nextNumber);
    }
}
