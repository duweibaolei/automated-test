package com.dwl.dao.test_management.infrastructure.repository.testcase;

import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseScopeRelation;
import com.dwl.model.domain.test_management.entity.CaseStep;
import com.dwl.model.domain.test_management.entity.CaseVersion;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

/**
 * 测试用例仓储实现
 * <p>
 * 基础设施层，实现领域层的 TestCaseRepository；事务边界保留在本类，
 * 聚合持久化、步骤同步与绑定关系分别委托给独立存储协作完成
 *
 * @Author ByDWL
 */
@Repository
@RequiredArgsConstructor
public class TestCaseRepositoryImpl implements TestCaseRepository {

    private final TestCaseAggregateStore aggregateStore;
    private final TestCaseStepStore stepStore;
    private final TestCaseBindingStore bindingStore;

    /**
     * 根据 ID 查找用例
     *
     * @param id 用例 ID
     * @return 用例聚合根，未找到返回 null
     */
    @Override
    public TestCase findById(Long id) {
        return aggregateStore.findById(id);
    }

    /**
     * 保存用例（新增或更新，含覆盖范围与步骤的增量同步）
     * <p>
     * 更新时由乐观锁插件校验版本号，影响行数为 0 说明版本已被其他请求推进，抛出版本冲突而不是静默成功；
     * 步骤按 ID 做差异同步，未携带步骤的更新不改动库内步骤
     *
     * @param testCase 用例聚合根
     * @return 保存后的用例
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TestCase save(TestCase testCase) {
        aggregateStore.persist(testCase);
        stepStore.syncSteps(testCase);
        return testCase;
    }

    /**
     * 根据 ID 删除用例（逻辑删除）
     *
     * @param id 用例 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        aggregateStore.deleteById(id);
    }

    /**
     * 判断用例是否存在
     *
     * @param id 用例 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return aggregateStore.existsById(id);
    }

    /**
     * 判断用例编号是否存在
     *
     * @param caseNo 用例编号
     * @return 存在返回 true
     */
    @Override
    public boolean existsByCaseNo(String caseNo) {
        return aggregateStore.existsByCaseNo(caseNo);
    }

    /**
     * 查询当前最大用例流水号
     *
     * @return 当前最大流水号，无记录时返回 null
     */
    @Override
    public Long findMaxCaseNoNumber() {
        return aggregateStore.findMaxCaseNoNumber();
    }

    /**
     * 查询模块下已存在的用例名称
     *
     * @param moduleName 模块名称
     * @param caseNames  待检查的用例名称
     * @return 已存在的用例名称
     */
    @Override
    public List<String> findExistingCaseNames(String moduleName, List<String> caseNames) {
        return aggregateStore.findExistingCaseNames(moduleName, caseNames);
    }

    /**
     * 查询模块下已存在的用例（含来源）
     *
     * @param moduleName 模块名称
     * @param caseNames  待检查的用例名称
     * @return 命中的用例列表
     */
    @Override
    public List<TestCase> findByModuleAndNames(String moduleName, List<String> caseNames) {
        return aggregateStore.findByModuleAndNames(moduleName, caseNames);
    }

    /**
     * 按 ID 批量查询用例摘要
     *
     * @param caseIds 用例 ID 集合
     * @return 命中的用例列表
     */
    @Override
    public List<TestCase> findByIds(Collection<Long> caseIds) {
        return aggregateStore.findByIds(caseIds);
    }

    /**
     * 按差异同步用例的覆盖范围
     *
     * @param caseId    用例 ID
     * @param relations 新的覆盖范围列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncScopeRelations(Long caseId, List<CaseScopeRelation> relations) {
        aggregateStore.syncScopeRelations(caseId, relations);
    }

    /**
     * 整体替换用例步骤
     *
     * @param caseId 用例 ID
     * @param steps  新步骤列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceSteps(Long caseId, List<CaseStep> steps) {
        stepStore.replaceSteps(caseId, steps);
    }

    /**
     * 追加绑定用例标签
     *
     * @param caseId 用例 ID
     * @param tagIds 标签 ID 列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addTagRelations(Long caseId, List<Long> tagIds) {
        bindingStore.addTagRelations(caseId, tagIds);
    }

    /**
     * 解绑用例标签
     *
     * @param caseId 用例 ID
     * @param tagIds 待解绑的标签 ID 列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeTagRelations(Long caseId, List<Long> tagIds) {
        bindingStore.removeTagRelations(caseId, tagIds);
    }

    /**
     * 追加绑定用例链路
     *
     * @param caseId  用例 ID
     * @param linkIds 链路 ID 列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addLinkRelations(Long caseId, List<Long> linkIds) {
        bindingStore.addLinkRelations(caseId, linkIds);
    }

    /**
     * 解绑用例链路
     *
     * @param caseId  用例 ID
     * @param linkIds 待解绑的链路 ID 列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeLinkRelations(Long caseId, List<Long> linkIds) {
        bindingStore.removeLinkRelations(caseId, linkIds);
    }

    /**
     * 追加绑定用例测试数据集
     *
     * @param caseId     用例 ID
     * @param dataSetIds 数据集 ID 列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addDataSetRelations(Long caseId, List<Long> dataSetIds) {
        bindingStore.addDataSetRelations(caseId, dataSetIds);
    }

    /**
     * 解绑用例测试数据集
     *
     * @param caseId     用例 ID
     * @param dataSetIds 待解绑的数据集 ID 列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeDataSetRelations(Long caseId, List<Long> dataSetIds) {
        bindingStore.removeDataSetRelations(caseId, dataSetIds);
    }

    /**
     * 查询用例的步骤列表
     *
     * @param caseId 用例 ID
     * @return 步骤列表
     */
    @Override
    public List<CaseStep> findSteps(Long caseId) {
        return stepStore.findSteps(caseId);
    }

    /**
     * 查询用例下的单个步骤
     *
     * @param caseId 用例 ID
     * @param stepId 步骤 ID
     * @return 步骤实体，不存在或不属于该用例时返回 null
     */
    @Override
    public CaseStep findStep(Long caseId, Long stepId) {
        return stepStore.findStep(caseId, stepId);
    }

    /**
     * 新增单个步骤
     *
     * @param step 步骤实体
     * @return 新步骤 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addStep(CaseStep step) {
        return stepStore.addStep(step);
    }

    /**
     * 更新单个步骤
     *
     * @param step 步骤实体
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStep(CaseStep step) {
        stepStore.updateStep(step);
    }

    /**
     * 逻辑删除单个步骤
     *
     * @param caseId 用例 ID
     * @param stepId 步骤 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeStep(Long caseId, Long stepId) {
        stepStore.removeStep(caseId, stepId);
    }

    /**
     * 按给定顺序重排步骤
     *
     * @param caseId         用例 ID
     * @param orderedStepIds 按目标顺序排列的步骤 ID 列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reorderSteps(Long caseId, List<Long> orderedStepIds) {
        stepStore.reorderSteps(caseId, orderedStepIds);
    }

    /**
     * 写入版本快照
     *
     * @param version 版本实体
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveVersion(CaseVersion version) {
        aggregateStore.saveVersion(version);
    }

    /**
     * 查询指定版本快照
     *
     * @param caseId  用例 ID
     * @param version 版本号
     * @return 版本实体，不存在时返回 null
     */
    @Override
    public CaseVersion findVersion(Long caseId, Integer version) {
        return aggregateStore.findVersion(caseId, version);
    }
}