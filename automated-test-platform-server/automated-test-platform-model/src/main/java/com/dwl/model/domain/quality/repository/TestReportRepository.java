package com.dwl.model.domain.quality.repository;

import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.quality.aggregate.TestReport;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

/**
 * 测试报告仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层；保存报告聚合根时同步写入新增的执行关联
 *
 * @Author ByDWL
 */
@Schema(description = """
        测试报告仓储接口
        
        定义在领域层，实现在基础设施层；保存报告聚合根时同步写入新增的执行关联
        """)
public interface TestReportRepository extends Repository<TestReport, Long> {

    /**
     * 按任务 ID 查找报告
     * <p>
     * 用于任务完成事件的幂等判断，同一执行记录已有报告时不再重复生成
     *
     * @param executionId 代表执行记录 ID
     * @return 报告聚合根，未找到返回 null
     */
    TestReport findByExecutionId(Long executionId);

    /**
     * 生成下一个报告编号
     *
     * @param reportDate 报告日期
     * @return 形如 RPT-20261116-0001 的报告编号
     */
    String nextReportNo(LocalDate reportDate);
}
