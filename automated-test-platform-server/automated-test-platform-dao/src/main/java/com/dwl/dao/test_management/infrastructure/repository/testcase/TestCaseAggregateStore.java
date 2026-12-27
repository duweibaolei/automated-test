package com.dwl.dao.test_management.infrastructure.repository.testcase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.dao.test_management.mapper.testcase.scope.CaseScopeRelationMapper;
import com.dwl.dao.test_management.mapper.testcase.version.CaseVersionMapper;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseScopeRelation;
import com.dwl.model.domain.test_management.entity.CaseVersion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.CASE_NO_PREFIX;

/**
 * 用例聚合持久化存储
 * <p>
 * 负责用例主表、覆盖范围与版本快照的读写，供仓储实现编排调用；
 * 步骤同步与标签/链路/数据集绑定由独立存储承担
 *
 * @Author ByDWL
 */
@Repository
@RequiredArgsConstructor
public class TestCaseAggregateStore {

    /** 协作依赖：{@link TestCaseMapper} */
    private final TestCaseMapper testCaseMapper;
    /** 协作依赖：{@link CaseScopeRelationMapper} */
    private final CaseScopeRelationMapper caseScopeRelationMapper;
    /** 协作依赖：{@link CaseVersionMapper} */
    private final CaseVersionMapper caseVersionMapper;

    /**
     * 根据 ID 查找用例
     *
     * @param id 用例 ID
     * @return 用例聚合根，未找到返回 null
     */
    public TestCase findById(Long id) {
        return testCaseMapper.selectById(id);
    }

    /**
     * 持久化用例主体与新增的覆盖范围
     * <p>
     * 更新时由乐观锁插件校验版本号，影响行数为 0 说明版本已被其他请求推进，抛出版本冲突而不是静默成功
     *
     * @param testCase 用例聚合根
     */
    public void persist(TestCase testCase) {
        if (!testCaseMapper.insertOrUpdate(testCase)) {
            throw new BusinessException(ErrorCode.CASE_VERSION_CONFLICT);
        }
        for (CaseScopeRelation relation : testCase.getScopeRelations()) {
            if (Objects.isNull(relation.getId())) {
                relation.setCaseId(testCase.getId());
                caseScopeRelationMapper.insert(relation);
            }
        }
    }

    /**
     * 根据 ID 逻辑删除用例
     *
     * @param id 用例 ID
     */
    public void deleteById(Long id) {
        // 逻辑删除由 MyBatis-Plus 全局配置处理
        testCaseMapper.deleteById(id);
    }

    /**
     * 判断用例是否存在
     *
     * @param id 用例 ID
     * @return 存在返回 true
     */
    public boolean existsById(Long id) {
        return testCaseMapper.exists(new LambdaQueryWrapper<TestCase>().eq(TestCase::getId, id));
    }

    /**
     * 判断用例编号是否存在
     *
     * @param caseNo 用例编号
     * @return 存在返回 true
     */
    public boolean existsByCaseNo(String caseNo) {
        return testCaseMapper.exists(new LambdaQueryWrapper<TestCase>().eq(TestCase::getCaseNo, caseNo));
    }

    /**
     * 查询当前最大用例流水号
     *
     * @return 当前最大流水号，无记录时返回 null
     */
    public Long findMaxCaseNoNumber() {
        return testCaseMapper.selectMaxCaseNoNumber(CASE_NO_PREFIX);
    }

    /**
     * 查询模块下已存在的用例名称
     *
     * @param moduleName 模块名称
     * @param caseNames  待检查的用例名称
     * @return 已存在的用例名称
     */
    public List<String> findExistingCaseNames(String moduleName, List<String> caseNames) {
        if (Objects.isNull(caseNames) || caseNames.isEmpty()) {
            return List.of();
        }
        return testCaseMapper.selectList(new LambdaQueryWrapper<TestCase>()
                        .eq(TestCase::getModuleName, moduleName)
                        .in(TestCase::getCaseName, caseNames))
                .stream()
                .map(TestCase::getCaseName)
                .toList();
    }

    /**
     * 查询模块下已存在的用例（含来源）
     *
     * @param moduleName 模块名称
     * @param caseNames  待检查的用例名称
     * @return 命中的用例列表
     */
    public List<TestCase> findByModuleAndNames(String moduleName, List<String> caseNames) {
        if (Objects.isNull(caseNames) || caseNames.isEmpty()) {
            return List.of();
        }
        return testCaseMapper.selectList(new LambdaQueryWrapper<TestCase>()
                .select(TestCase::getId, TestCase::getCaseNo, TestCase::getCaseName, TestCase::getModuleName,
                        TestCase::getSource, TestCase::getVersion, TestCase::getDescription,
                        TestCase::getPriority)
                .eq(TestCase::getModuleName, moduleName)
                .in(TestCase::getCaseName, caseNames));
    }

    /**
     * 按 ID 批量查询用例摘要
     *
     * @param ids 用例 ID 集合
     * @return 命中的用例摘要列表
     */
    public List<TestCase> findByIds(Collection<Long> ids) {
        if (Objects.isNull(ids) || ids.isEmpty()) {
            return List.of();
        }
        return testCaseMapper.selectList(new LambdaQueryWrapper<TestCase>()
                .select(TestCase::getId, TestCase::getModuleName, TestCase::getGenerationSource,
                        TestCase::getSource, TestCase::getPriority)
                .in(TestCase::getId, ids));
    }

    /**
     * 按差异同步用例的覆盖范围
     * <p>
     * 保留未变的行；新声明的模式直接插入；已逻辑删除的模式复活原行而不是重新插入，避免唯一键冲突；被移除的行做逻辑删除
     *
     * @param caseId    用例 ID
     * @param relations 新的覆盖范围列表
     */
    public void syncScopeRelations(Long caseId, List<CaseScopeRelation> relations) {
        Map<ScopeKey, CaseScopeRelation> pending = new LinkedHashMap<>();
        if (Objects.nonNull(relations)) {
            for (CaseScopeRelation relation : relations) {
                if (Objects.isNull(relation)) {
                    continue;
                }
                pending.put(new ScopeKey(relation.getScopeType(), relation.getScopePathPattern()), relation);
            }
        }

        List<CaseScopeRelation> existing =
                caseScopeRelationMapper.selectAllByCaseIdIncludingDeleted(caseId);
        for (CaseScopeRelation row : existing) {
            CaseScopeRelation wanted = pending.remove(new ScopeKey(row.getScopeType(), row.getScopePathPattern()));
            if (Objects.isNull(wanted)) {
                if (!isDeleted(row.getIsDelete())) {
                    caseScopeRelationMapper.logicallyDeleteById(row.getId());
                }
            } else if (isDeleted(row.getIsDelete())) {
                caseScopeRelationMapper.reviveById(row.getId());
            }
        }

        for (CaseScopeRelation relation : pending.values()) {
            relation.setCaseId(caseId);
            caseScopeRelationMapper.insert(relation);
        }
    }

    /**
     * 写入版本快照
     *
     * @param version 版本实体
     */
    public void saveVersion(CaseVersion version) {
        caseVersionMapper.insert(version);
    }

    /**
     * 查询指定版本快照
     *
     * @param caseId  用例 ID
     * @param version 版本号
     * @return 版本实体，不存在时返回 null
     */
    public CaseVersion findVersion(Long caseId, Integer version) {
        return caseVersionMapper.selectOne(new LambdaQueryWrapper<CaseVersion>()
                .eq(CaseVersion::getCaseId, caseId)
                .eq(CaseVersion::getVersion, version));
    }

    /**
     * 判断逻辑删除标识是否已删除
     *
     * @param isDelete 逻辑删除标识
     * @return 已删除返回 true
     */
    private boolean isDeleted(Integer isDelete) {
        return Objects.nonNull(isDelete) && isDelete != 0;
    }

    /**
     * 覆盖范围唯一标识：类型 + 路径模式
     *
     * @param scopeType        范围类型
     * @param scopePathPattern 范围路径模式
     */
    private record ScopeKey(String scopeType, String scopePathPattern) {
    }
}