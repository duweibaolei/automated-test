package com.dwl.model.domain.test_management.repository;

import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseScopeRelation;
import com.dwl.model.domain.test_management.entity.CaseStep;
import com.dwl.model.domain.test_management.entity.CaseVersion;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Collection;

/**
 * 测试用例仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层；保存聚合根时同步写入聚合内新增的覆盖范围。
 *
 * @Author ByDWL
 */
@Schema(description = """
        测试用例仓储接口
        
        定义在领域层，实现在基础设施层；保存聚合根时同步写入聚合内新增的覆盖范围。
        """)
public interface TestCaseRepository extends Repository<TestCase, Long> {

    /**
     * 判断用例编号是否存在
     *
     * @param caseNo 用例编号
     * @return 存在返回 true
     */
    boolean existsByCaseNo(String caseNo);

    /**
     * 查询当前最大用例流水号
     * <p>
     * 已逻辑删除的记录同样参与计算，避免编号被复用后撞唯一键；编号递增与格式拼装由领域服务完成。
     *
     * @return 当前最大流水号，无记录时返回 null
     */
    Long findMaxCaseNoNumber();

    /**
     * 查询模块下已存在的用例名称
     * <p>
     * 用于 AI 生成草稿的同名去重，只匹配未删除用例。
     *
     * @param moduleName 模块名称
     * @param caseNames  待检查的用例名称
     * @return 已存在的用例名称
     */
    List<String> findExistingCaseNames(String moduleName, List<String> caseNames);

    /**
     * 按 ID 批量查询用例摘要
     * <p>
     * 只填充自动打标需要的字段：ID、所属模块、AI 生成来源、用例来源与优先级。
     *
     * @param caseIds 用例 ID 集合
     * @return 命中的用例列表，入参为空时返回空列表
     */
    List<TestCase> findByIds(Collection<Long> caseIds);

    /**
     * 查询模块下已存在的用例（含来源）
     * <p>
     * 供 AI 生成草稿的冲突分类使用：人工参与维护的用例标记建议更新，纯自动用例按重复跳过。
     *
     * @param moduleName 模块名称
     * @param caseNames  待检查的用例名称
     * @return 命中的用例列表，只含冲突判定所需字段
     */
    List<TestCase> findByModuleAndNames(String moduleName, List<String> caseNames);

    /**
     * 按差异同步用例的覆盖范围
     * <p>
     * 保留未变的行，新增新声明的模式，移除的行做逻辑删除；唯一键 uk_case_scope
     * 不含 is_delete，已逻辑删除的模式在重新声明时复活原行而不是重新插入，
     * 因此不会出现「移除后无法重新声明同一模式」。
     *
     * @param caseId    用例 ID
     * @param relations 新的覆盖范围列表
     */
    void syncScopeRelations(Long caseId, List<CaseScopeRelation> relations);

    /**
     * 整体替换用例步骤
     * <p>
     * 先逻辑删除该用例现有步骤，再按传入顺序插入新步骤；与覆盖范围不同，
     * 步骤没有唯一键，无需复活原行。
     *
     * @param caseId 用例 ID
     * @param steps  新步骤列表
     */
    void replaceSteps(Long caseId, List<CaseStep> steps);

    /**
     * 查询用例的步骤列表
     * <p>
     * 只返回未删除步骤，按步骤顺序升序。
     *
     * @param caseId 用例 ID
     * @return 步骤列表，无步骤时返回空列表
     */
    List<CaseStep> findSteps(Long caseId);

    /**
     * 查询用例下的单个步骤
     *
     * @param caseId 用例 ID
     * @param stepId 步骤 ID
     * @return 步骤实体，不存在或不属于该用例时返回 null
     */
    CaseStep findStep(Long caseId, Long stepId);

    /**
     * 新增单个步骤
     *
     * @param step 步骤实体
     * @return 新步骤 ID
     */
    Long addStep(CaseStep step);

    /**
     * 更新单个步骤
     *
     * @param step 步骤实体
     */
    void updateStep(CaseStep step);

    /**
     * 逻辑删除单个步骤
     *
     * @param caseId 用例 ID
     * @param stepId 步骤 ID
     */
    void removeStep(Long caseId, Long stepId);

    /**
     * 按给定顺序重排步骤
     * <p>
     * 列表下标决定新的步骤顺序，从 1 开始连续编号。
     *
     * @param caseId         用例 ID
     * @param orderedStepIds 按目标顺序排列的步骤 ID 列表
     */
    void reorderSteps(Long caseId, List<Long> orderedStepIds);

    /**
     * 写入版本快照
     *
     * @param version 版本实体
     */
    void saveVersion(CaseVersion version);

    /**
     * 查询指定版本快照
     *
     * @param caseId  用例 ID
     * @param version 版本号
     * @return 版本实体，不存在时返回 null
     */
    CaseVersion findVersion(Long caseId, Integer version);

    /**
     * 追加绑定用例标签（重复绑定幂等）
     * <p>
     * 已存在的未删除关联保持不变；已逻辑删除的关联复活原行，避免唯一键 uk_case_tag 冲突。
     *
     * @param caseId 用例 ID
     * @param tagIds 标签 ID 列表
     */
    void addTagRelations(Long caseId, List<Long> tagIds);

    /**
     * 解绑用例标签
     * <p>
     * tagIds 为 null 或空列表表示清空该用例的全部标签绑定。
     *
     * @param caseId 用例 ID
     * @param tagIds 待解绑的标签 ID 列表
     */
    void removeTagRelations(Long caseId, List<Long> tagIds);

    /**
     * 追加绑定用例链路（重复绑定幂等）
     * <p>
     * 已存在的未删除关联保持不变；已逻辑删除的关联复活原行，避免唯一键 uk_case_link 冲突。
     *
     * @param caseId  用例 ID
     * @param linkIds 链路 ID 列表
     */
    void addLinkRelations(Long caseId, List<Long> linkIds);

    /**
     * 解绑用例链路
     * <p>
     * linkIds 为 null 或空列表表示清空该用例的全部链路绑定。
     *
     * @param caseId  用例 ID
     * @param linkIds 待解绑的链路 ID 列表
     */
    void removeLinkRelations(Long caseId, List<Long> linkIds);

    /**
     * 追加绑定用例测试数据集（重复绑定幂等）
     * <p>
     * 已存在的未删除关联保持不变；已逻辑删除的关联复活原行，避免唯一键 uk_case_dataset 冲突。
     *
     * @param caseId     用例 ID
     * @param dataSetIds 数据集 ID 列表
     */
    void addDataSetRelations(Long caseId, List<Long> dataSetIds);

    /**
     * 解绑用例测试数据集
     * <p>
     * dataSetIds 为 null 或空列表表示清空该用例的全部数据集绑定。
     *
     * @param caseId     用例 ID
     * @param dataSetIds 待解绑的数据集 ID 列表
     */
    void removeDataSetRelations(Long caseId, List<Long> dataSetIds);
}
