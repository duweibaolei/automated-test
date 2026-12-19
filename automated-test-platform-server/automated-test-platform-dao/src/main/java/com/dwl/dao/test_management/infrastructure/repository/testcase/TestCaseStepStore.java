package com.dwl.dao.test_management.infrastructure.repository.testcase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.test_management.mapper.testcase.step.CaseStepMapper;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseStep;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 用例步骤存储
 * <p>
 * 负责步骤的差异同步、整体替换、单步增删改与重排，从用例仓储实现中拆出以控制单类职责
 *
 * @Author ByDWL
 */
@Schema(description = """
        用例步骤存储
        
        负责步骤的差异同步、整体替换、单步增删改与重排，从用例仓储实现中拆出以控制单类职责
        """)
@Repository
@RequiredArgsConstructor
public class TestCaseStepStore {

    private final CaseStepMapper caseStepMapper;

    /**
     * 按步骤 ID 差异同步用例步骤
     * <p>
     * 新增步骤插入，已有步骤更新，库内存在但聚合内已移除的步骤逻辑删除；聚合未携带步骤时直接返回，
     * 避免只更新用例主体的调用把库内步骤全部删除；case_step 没有唯一键，移除后重建不会冲突
     *
     * @param testCase 用例聚合根
     */
    public void syncSteps(TestCase testCase) {
        List<CaseStep> steps = testCase.getSteps();
        if (Objects.isNull(steps) || steps.isEmpty()) {
            return;
        }
        List<CaseStep> existing = caseStepMapper.selectList(
                new LambdaQueryWrapper<CaseStep>().eq(CaseStep::getCaseId, testCase.getId()));
        Set<Long> incomingIds = new LinkedHashSet<>();
        for (CaseStep step : steps) {
            if (Objects.isNull(step)) {
                continue;
            }
            step.setCaseId(testCase.getId());
            if (Objects.isNull(step.getId())) {
                caseStepMapper.insert(step);
            } else {
                incomingIds.add(step.getId());
                caseStepMapper.updateById(step);
            }
        }
        for (CaseStep row : existing) {
            if (!incomingIds.contains(row.getId())) {
                caseStepMapper.deleteById(row.getId());
            }
        }
    }

    /**
     * 整体替换用例步骤
     * <p>
     * 先逻辑删除现有步骤再插入新步骤；CaseStep 继承的逻辑删除字段由 MyBatis-Plus 自动转换 delete 语句，
     * 查询侧只返回未删除步骤
     *
     * @param caseId 用例 ID
     * @param steps  新步骤列表
     */
    public void replaceSteps(Long caseId, List<CaseStep> steps) {
        caseStepMapper.delete(new LambdaQueryWrapper<CaseStep>().eq(CaseStep::getCaseId, caseId));
        if (Objects.isNull(steps)) {
            return;
        }
        for (CaseStep step : steps) {
            if (Objects.isNull(step)) {
                continue;
            }
            step.setId(null);
            step.setCaseId(caseId);
            caseStepMapper.insert(step);
        }
    }

    /**
     * 查询用例的步骤列表
     *
     * @param caseId 用例 ID
     * @return 步骤列表
     */
    public List<CaseStep> findSteps(Long caseId) {
        return caseStepMapper.selectList(new LambdaQueryWrapper<CaseStep>()
                .eq(CaseStep::getCaseId, caseId)
                .orderByAsc(CaseStep::getStepOrder)
                .orderByAsc(CaseStep::getId));
    }

    /**
     * 查询用例下的单个步骤
     *
     * @param caseId 用例 ID
     * @param stepId 步骤 ID
     * @return 步骤实体，不存在或不属于该用例时返回 null
     */
    public CaseStep findStep(Long caseId, Long stepId) {
        if (Objects.isNull(caseId) || Objects.isNull(stepId)) {
            return null;
        }
        CaseStep step = caseStepMapper.selectById(stepId);
        if (Objects.isNull(step) || !caseId.equals(step.getCaseId())) {
            return null;
        }
        return step;
    }

    /**
     * 新增单个步骤
     *
     * @param step 步骤实体
     * @return 新步骤 ID
     */
    public Long addStep(CaseStep step) {
        caseStepMapper.insert(step);
        return step.getId();
    }

    /**
     * 更新单个步骤
     *
     * @param step 步骤实体
     */
    public void updateStep(CaseStep step) {
        caseStepMapper.updateById(step);
    }

    /**
     * 逻辑删除单个步骤
     *
     * @param caseId 用例 ID
     * @param stepId 步骤 ID
     */
    public void removeStep(Long caseId, Long stepId) {
        if (Objects.isNull(findStep(caseId, stepId))) {
            throw new BusinessException(ErrorCode.CASE_STEP_NOT_FOUND);
        }
        caseStepMapper.deleteById(stepId);
    }

    /**
     * 按给定顺序重排步骤
     *
     * @param caseId         用例 ID
     * @param orderedStepIds 按目标顺序排列的步骤 ID 列表
     */
    public void reorderSteps(Long caseId, List<Long> orderedStepIds) {
        if (Objects.isNull(orderedStepIds) || orderedStepIds.isEmpty()) {
            return;
        }
        int order = 1;
        for (Long stepId : orderedStepIds) {
            CaseStep step = caseStepMapper.selectById(stepId);
            if (Objects.isNull(step) || !caseId.equals(step.getCaseId())) {
                throw new BusinessException(ErrorCode.CASE_STEP_NOT_FOUND);
            }
            if (!Integer.valueOf(order).equals(step.getStepOrder())) {
                step.setStepOrder(order);
                caseStepMapper.updateById(step);
            }
            order++;
        }
    }
}
