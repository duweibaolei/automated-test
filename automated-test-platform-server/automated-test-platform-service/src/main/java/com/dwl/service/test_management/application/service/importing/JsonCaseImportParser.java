package com.dwl.service.test_management.application.service.importing;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.json.JsonUtils;
import com.dwl.service.test_management.application.dto.TestCaseImportRow;
import com.dwl.service.test_management.application.port.dto.AiGeneratedStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * JSON 用例导入解析器
 * <p>
 * 读取用例对象数组并逐行组装用例导入行，单行失败通过行内错误收集，不中断其他行
 *
 * @Author ByDWL
 */
@Slf4j
@Component
public class JsonCaseImportParser {

    /**
     * 解析 JSON 文本
     *
     * @param text 文本内容
     * @return 行解析结果
     */
    public List<TestCaseImportRow> parse(String text) {
        JsonNode root;
        try {
            root = JsonUtils.defaultMapper().readTree(text);
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "JSON 解析失败，请检查文件格式");
        }
        if (Objects.isNull(root) || !root.isArray()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "JSON 根节点必须是数组");
        }
        List<TestCaseImportRow> rows = new ArrayList<>();
        int rowNo = 0;
        for (JsonNode node : root) {
            rowNo++;
            TestCaseImportRow row = TestCaseImportRow.builder()
                    .rowNo(rowNo)
                    .caseName(text(node, "caseName"))
                    .moduleName(text(node, "moduleName"))
                    .priority(text(node, "priority"))
                    .description(text(node, "description"))
                    .build();
            if (!node.isObject()) {
                row.addError("数据行必须是 JSON 对象");
                rows.add(row);
                continue;
            }
            parseJsonSteps(node.get("steps"), row);
            parseJsonAssertions(node.get("assertions"), row);
            TestCaseImportRowValidator.validate(row);
            rows.add(row);
        }
        return rows;
    }

    /**
     * 解析 JSON 步骤数组
     *
     * @param stepsNode 步骤节点
     * @param row       目标行
     */
    private void parseJsonSteps(JsonNode stepsNode, TestCaseImportRow row) {
        if (Objects.isNull(stepsNode) || stepsNode.isNull()) {
            return;
        }
        if (!stepsNode.isArray()) {
            row.addError("steps 必须是数组");
            return;
        }
        int stepNo = 0;
        for (JsonNode stepNode : stepsNode) {
            stepNo++;
            if (!stepNode.isObject()) {
                row.addError("第 " + stepNo + " 步必须是 JSON 对象");
                continue;
            }
            row.getSteps().add(AiGeneratedStep.builder()
                    .action(text(stepNode, "action"))
                    .target(text(stepNode, "target"))
                    .value(text(stepNode, "value"))
                    .build());
        }
    }

    /**
     * 解析 JSON 断言数组
     *
     * @param assertionsNode 断言节点
     * @param row            目标行
     */
    private void parseJsonAssertions(JsonNode assertionsNode, TestCaseImportRow row) {
        if (Objects.isNull(assertionsNode) || assertionsNode.isNull()) {
            return;
        }
        if (!assertionsNode.isArray()) {
            row.addError("assertions 必须是数组");
            return;
        }
        for (JsonNode assertionNode : assertionsNode) {
            if (Objects.isNull(assertionNode) || assertionNode.isNull()) {
                continue;
            }
            row.getAssertions().add(assertionNode.asString(""));
        }
    }

    /**
     * 读取 JSON 文本字段
     *
     * @param node  JSON 节点
     * @param field 字段名
     * @return 去空格文本，缺失时返回 null
     */
    private String text(JsonNode node, String field) {
        if (Objects.isNull(node) || !node.hasNonNull(field)) {
            return null;
        }
        String value = node.get(field).asString("");
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}