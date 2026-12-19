package com.dwl.model.domain.execution.port.context;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 可执行步骤读模型
 * <p>
 * 执行域下发给执行节点的最小步骤定义，已合并用例步骤与页面元素的定位信息
 *
 * @param stepOrder          步骤序号
 * @param elementId          元素 ID
 * @param actionType         动作类型
 * @param actionValue        动作入参
 * @param assertType         断言类型
 * @param assertValue        断言期望值
 * @param waitTimeout        等待超时 (毫秒)
 * @param description        步骤描述
 * @param locatorType        主定位类型
 * @param locatorValue       主定位值
 * @param backupLocatorType  备份定位类型
 * @param backupLocatorValue 备份定位值
 * @Author ByDWL
 */
@Schema(description = """
        可执行步骤读模型
        
        执行域下发给执行节点的最小步骤定义，已合并用例步骤与页面元素的定位信息
        """)
public record ExecutableStep(
        @Schema(description = "步骤序号") Integer stepOrder,
        @Schema(description = "元素 ID") Long elementId,
        @Schema(description = "动作类型") String actionType,
        @Schema(description = "动作入参") String actionValue,
        @Schema(description = "断言类型") String assertType,
        @Schema(description = "断言期望值") String assertValue,
        @Schema(description = "等待超时（毫秒）") Integer waitTimeout,
        @Schema(description = "步骤描述") String description,
        @Schema(description = "主定位类型") String locatorType,
        @Schema(description = "主定位值") String locatorValue,
        @Schema(description = "备份定位类型") String backupLocatorType,
        @Schema(description = "备份定位值") String backupLocatorValue
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
