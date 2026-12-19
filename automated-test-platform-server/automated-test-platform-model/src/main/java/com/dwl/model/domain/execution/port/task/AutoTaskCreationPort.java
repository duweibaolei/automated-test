package com.dwl.model.domain.execution.port.task;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 自动任务创建端口
 * <p>
 * 由执行域声明、由 service 层实现；代码分析域的圈选流程只依赖本端口，
 * 不直接引用执行域的 Handler 或 Repository
 *
 * @Author ByDWL
 */
@Schema(description = """
        自动任务创建端口
        
        由执行域声明、由 service 层实现；代码分析域的圈选流程只依赖本端口，
        不直接引用执行域的 Handler 或 Repository
        """)
public interface AutoTaskCreationPort {

    /**
     * 按分析 ID 创建自动来源任务
     * <p>
     * 按 analysis_id 幂等；只创建任务，不触发执行
     *
     * @param analysisId 变更分析 ID
     * @param caseIds    圈选出的用例 ID
     * @return 新任务 ID；已存在或入参无效时返回 null
     */
    Long createAutoTask(Long analysisId, List<Long> caseIds);

    /**
     * 按分析 ID 创建人工触发的回归任务
     * <p>
     * 不按 analysis_id 幂等：允许同一分析多次生成回归任务；只创建 pending 任务，不触发执行
     *
     * @param analysisId 变更分析 ID
     * @param taskName   任务名称；为空时使用默认名称
     * @param caseIds    纳入任务的用例 ID
     * @return 新任务 ID；入参无效时返回 null
     */
    Long createRegressionTask(Long analysisId, String taskName, List<Long> caseIds);
}
