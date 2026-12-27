package com.dwl.service.test_management.application.service;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.json.JsonUtils;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseStep;
import com.dwl.model.domain.test_management.entity.CaseVersion;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 用例步骤版本记录器
 * <p>
 * 步骤写操作的公共收尾：推进用例版本、刷新最后修改人，并把当前用例与步骤写入
 * case_version 快照，保证每次步骤变更都留一版
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class CaseStepVersionRecorder {

    /** 协作依赖：{@link TestCaseRepository} */
    private final TestCaseRepository testCaseRepository;

    private static @NonNull List<Map<String, Object>> getMaps(List<CaseStep> steps) {
        List<Map<String, Object>> stepList = new ArrayList<>(steps.size());
        for (CaseStep step : steps) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("stepOrder", step.getStepOrder());
            item.put("elementId", step.getElementId());
            item.put("actionType", step.getActionType());
            item.put("actionValue", step.getActionValue());
            item.put("assertType", step.getAssertType());
            item.put("assertValue", step.getAssertValue());
            item.put("waitTimeout", step.getWaitTimeout());
            item.put("description", step.getDescription());
            stepList.add(item);
        }
        return stepList;
    }

    /**
     * 记录一次步骤变更的版本快照
     *
     * @param caseId        用例 ID
     * @param changeSummary 变更摘要
     * @param modifiedBy    修改人 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void record(Long caseId, String changeSummary, Long modifiedBy) {
        TestCase testCase = testCaseRepository.findById(caseId);
        if (Objects.isNull(testCase)) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }

        // 刷新最后修改人并保存，版本号由乐观锁插件自增
        testCase.updateBasicInfo(null, null, null, null, null, null, null, modifiedBy);
        testCaseRepository.save(testCase);

        // 回读版本号，不依赖插件是否回写实体
        recordSnapshot(caseId, changeSummary, modifiedBy);
    }

    /**
     * 为用例当前状态写入版本快照
     * <p>
     * 调用方需已完成主表与步骤写入；这里只回读版本号并落快照，不再改动用例
     *
     * @param caseId        用例 ID
     * @param changeSummary 变更摘要
     * @param modifiedBy    修改人 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void recordSnapshot(Long caseId, String changeSummary, Long modifiedBy) {
        TestCase saved = testCaseRepository.findById(caseId);
        if (Objects.isNull(saved)) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }
        List<CaseStep> steps = testCaseRepository.findSteps(caseId);
        String snapshotJson = buildSnapshot(saved, steps, saved.getVersion());
        testCaseRepository.saveVersion(
                CaseVersion.create(caseId, saved.getVersion(), snapshotJson, changeSummary, modifiedBy));
    }

    /**
     * 组装用例与步骤的快照 JSON
     *
     * @param testCase 用例聚合根
     * @param steps    步骤列表
     * @param version  快照版本号
     * @return 快照 JSON
     */
    private String buildSnapshot(TestCase testCase, List<CaseStep> steps, Integer version) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("caseId", testCase.getId());
        snapshot.put("caseNo", testCase.getCaseNo());
        snapshot.put("caseName", testCase.getCaseName());
        snapshot.put("moduleName", testCase.getModuleName());
        snapshot.put("source", testCase.getSource());
        snapshot.put("status", testCase.getStatus());
        snapshot.put("priority", testCase.getPriority());
        snapshot.put("version", version);
        snapshot.put("description", testCase.getDescription());
        snapshot.put("preCondition", testCase.getPreCondition());
        snapshot.put("envId", testCase.getEnvId());

        List<Map<String, Object>> stepList = getMaps(steps);
        snapshot.put("steps", stepList);

        try {
            return JsonUtils.defaultMapper().writeValueAsString(snapshot);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用例版本快照序列化失败：" + e.getMessage());
        }
    }
}
