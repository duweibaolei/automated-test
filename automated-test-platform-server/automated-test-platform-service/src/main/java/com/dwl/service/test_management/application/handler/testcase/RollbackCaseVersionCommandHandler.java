package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.json.JsonUtils;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseStep;
import com.dwl.model.domain.test_management.entity.CaseVersion;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.test_management.application.command.testcase.version.RollbackCaseVersionCommand;
import com.dwl.service.test_management.application.service.CaseStepVersionRecorder;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 用例版本回滚命令处理器
 * <p>
 * 流程：加载用例 -> 可选的乐观锁前置校验 -> 读取目标版本快照 ->
 * 按快照恢复基础字段与步骤 -> 保存 -> 追加一条新版本快照
 * <p>
 * 回滚本身也留痕：目标版本不删除，用例版本号继续递增
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        用例版本回滚命令处理器
        
        流程：加载用例 -> 可选的乐观锁前置校验 -> 读取目标版本快照 ->按快照恢复基础字段与步骤 -> 保存 -> 追加一条新版本快照
        
        回滚本身也留痕：目标版本不删除，用例版本号继续递增
        """)
public class RollbackCaseVersionCommandHandler {

    private final TestCaseRepository testCaseRepository;
    private final CaseStepVersionRecorder caseStepVersionRecorder;

    /**
     * 处理用例版本回滚命令
     *
     * @param command 回滚命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(RollbackCaseVersionCommand command) {
        Long caseId = command.getCaseId();
        TestCase testCase = testCaseRepository.findById(caseId);
        if (Objects.isNull(testCase)) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }
        if (Objects.nonNull(command.getExpectedVersion())
                && !command.getExpectedVersion().equals(testCase.getVersion())) {
            throw new BusinessException(ErrorCode.CASE_VERSION_CONFLICT);
        }
        CaseVersion target = testCaseRepository.findVersion(caseId, command.getVersion());
        if (Objects.isNull(target)) {
            throw new BusinessException(ErrorCode.CASE_VERSION_NOT_FOUND);
        }

        JsonNode snapshot = parseSnapshot(target);
        Long operatorId = SecurityUtil.getCurrentUserId();
        testCase.restoreFromSnapshot(
                text(snapshot, "caseName"),
                text(snapshot, "moduleName"),
                text(snapshot, "source"),
                text(snapshot, "status"),
                text(snapshot, "priority"),
                text(snapshot, "description"),
                text(snapshot, "preCondition"),
                longValue(snapshot, "envId"),
                operatorId);
        testCaseRepository.save(testCase);

        testCase.replaceSteps(toSteps(snapshot.path("steps")));
        testCaseRepository.replaceSteps(caseId, testCase.getSteps());
        caseStepVersionRecorder.recordSnapshot(caseId, "回滚到版本 v" + command.getVersion(), operatorId);
        log.info("用例已回滚至指定版本：id={}，version={}", caseId, command.getVersion());
    }

    /**
     * 解析版本快照
     *
     * @param version 版本实体
     * @return 快照根节点
     */
    private JsonNode parseSnapshot(CaseVersion version) {
        try {
            JsonNode root = JsonUtils.defaultMapper().readTree(version.getSnapshotJson());
            if (Objects.isNull(root) || !root.isObject()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "用例版本快照格式不合法");
            }
            return root;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用例版本快照解析失败：" + e.getMessage());
        }
    }

    /**
     * 把快照步骤转换为聚合内步骤
     *
     * @param stepsNode 快照中的步骤数组
     * @return 步骤列表
     */
    private List<CaseStep> toSteps(JsonNode stepsNode) {
        List<CaseStep> steps = new ArrayList<>();
        if (Objects.isNull(stepsNode) || !stepsNode.isArray()) {
            return steps;
        }
        for (JsonNode node : stepsNode) {
            steps.add(CaseStep.builder()
                    .elementId(longValue(node, "elementId"))
                    .actionType(text(node, "actionType"))
                    .actionValue(text(node, "actionValue"))
                    .assertType(text(node, "assertType"))
                    .assertValue(text(node, "assertValue"))
                    .waitTimeout(intValue(node, "waitTimeout"))
                    .description(text(node, "description"))
                    .build());
        }
        return steps;
    }

    /**
     * 读取文本字段，缺失或 null 返回 null
     *
     * @param node  父节点
     * @param field 字段名
     * @return 文本值
     */
    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return Objects.isNull(value) || value.isNull() ? null : value.asString();
    }

    /**
     * 读取 Long 字段，缺失或 null 返回 null
     *
     * @param node  父节点
     * @param field 字段名
     * @return Long 值
     */
    private Long longValue(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return Objects.isNull(value) || value.isNull() ? null : value.asLong();
    }

    /**
     * 读取 Integer 字段，缺失或 null 返回 null
     *
     * @param node  父节点
     * @param field 字段名
     * @return Integer 值
     */
    private Integer intValue(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return Objects.isNull(value) || value.isNull() ? null : value.asInt();
    }
}