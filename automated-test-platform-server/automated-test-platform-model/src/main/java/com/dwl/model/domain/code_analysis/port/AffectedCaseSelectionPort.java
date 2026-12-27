package com.dwl.model.domain.code_analysis.port;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 受影响用例圈选端口
 * <p>
 * 代码分析域定义、测试管理域 ACL 实现的跨域写端口：
 * 按分析 ID 读取已落库的影响范围，匹配用例并幂等写入 case_analysis_relation。
 *
 * @Author ByDWL
 */
@Schema(description = """
        受影响用例圈选端口
        
        代码分析域定义、测试管理域 ACL 实现的跨域写端口：
        按分析 ID 读取已落库的影响范围，匹配用例并幂等写入 case_analysis_relation。
        """)
public interface AffectedCaseSelectionPort {

    /**
     * 圈选分析下的受影响用例并落关联
     * <p>
     * 幂等语义：已存在 (case_id，analysis_id) 关联的用例直接跳过；
     * 并发冲突由唯一键 uk_case_analysis 兜底。
     *
     * @param analysisId 分析 ID
     * @return 本次新增的关联数量
     */
    int selectAffectedCases(Long analysisId);

    /**
     * 按当前选中的影响范围重算用例关联
     * <p>
     * 人工增删或覆盖后调用：不再命中任何选中范围的用例关联会被物理删除，
     * 新命中的用例补写关联；幂等，可重复消费。
     *
     * @param analysisId 分析 ID
     * @return 本次新增的关联数量
     */
    int recomputeAffectedCases(Long analysisId);

    /**
     * 查询分析下已落关联的用例 ID
     * <p>
     * 供执行域按圈选结果创建自动任务，只读；由测试管理域 ACL 实现
     *
     * @param analysisId 分析 ID
     * @return 去重后的用例 ID 列表
     */
    List<Long> findSelectedCaseIds(Long analysisId);

    /**
     * 把本次分析自动生成的用例补写为受影响关联
     * <p>
     * 以新增影响、待处理状态幂等写入；已存在关联的用例保持不变，由测试管理域 ACL 实现
     *
     * @param analysisId 分析 ID
     * @param caseIds    自动生成的用例 ID 列表
     * @return 本次新增的关联数量
     */
    int linkGeneratedCases(Long analysisId, List<Long> caseIds);
}