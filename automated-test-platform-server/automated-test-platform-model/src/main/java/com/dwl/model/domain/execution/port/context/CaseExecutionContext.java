package com.dwl.model.domain.execution.port.context;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 用例执行上下文读模型
 * <p>
 * 执行域按用例获得的运行数据：用例环境、前置条件文本与数据集参数；
 * 数据集仅取最早绑定的一份，多份绑定时由 warnings 标记。
 * 前置条件只做文本透传 (TD-144 已确认维持现状): 节点仅展示，不解析、不执行
 *
 * @param caseId       用例 ID
 * @param envId        用例环境 ID
 * @param preCondition 前置条件文本
 * @param dataSetId    数据集 ID
 * @param dataSetName  数据集名称
 * @param caseData     数据集键值
 * @param warnings     上下文告警
 * @Author ByDWL
 */
@Schema(description = """
        用例执行上下文读模型
        
        执行域按用例获得的运行数据：用例环境、前置条件文本与数据集参数；
        数据集仅取最早绑定的一份，多份绑定时由 warnings 标记。
        前置条件只做文本透传 (TD-144 已确认维持现状): 节点仅展示，不解析、不执行
        """)
public record CaseExecutionContext(
        @Schema(description = "用例 ID") Long caseId,
        @Schema(description = "用例环境 ID") Long envId,
        @Schema(description = "前置条件文本，仅展示不执行") String preCondition,
        @Schema(description = "数据集 ID") Long dataSetId,
        @Schema(description = "数据集名称") String dataSetName,
        @Schema(description = "数据集键值") Map<String, Object> caseData,
        @Schema(description = "上下文告警") List<String> warnings
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
