package com.dwl.service.test_management.application.service.importing;

import com.dwl.common.enums.testmanagement.CasePriority;
import com.dwl.common.util.StringUtils;
import com.dwl.service.test_management.application.dto.TestCaseImportRow;
import com.dwl.service.test_management.application.port.dto.AiGeneratedStep;

/**
 * 用例导入行校验器
 * <p>
 * 对 CSV 与 JSON 解析出的行执行统一字段校验，保证两种格式的错误文案与默认值一致
 *
 * @Author ByDWL
 */
final class TestCaseImportRowValidator {

    private TestCaseImportRowValidator() {
    }

    /**
     * 行级字段校验
     *
     * @param row 目标行
     */
    static void validate(TestCaseImportRow row) {
        if (!StringUtils.isNotNull(row.getCaseName())) {
            row.addError("caseName 不能为空");
        }
        if (!StringUtils.isNotNull(row.getModuleName())) {
            row.addError("moduleName 不能为空");
        }
        if (!StringUtils.isNotNull(row.getPriority())) {
            row.setPriority(CasePriority.P2.getCode());
        } else if (!CasePriority.exists(row.getPriority())) {
            row.addError("priority 仅支持 P0/P1/P2");
        }
        int stepNo = 0;
        for (AiGeneratedStep step : row.getSteps()) {
            stepNo++;
            if (!StringUtils.isNotNull(step.getAction())) {
                row.addError("第 " + stepNo + " 步缺少 action");
            }
        }
    }
}