package com.dwl.service.execution.application.vo.task;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.vo.BaseVO;
import com.dwl.model.domain.execution.aggregate.TestTask;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;
import java.util.List;

/**
 * 测试任务详情视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = TestTask.class, includeSuperclass = false,
        exclude = {"attemptNo", "caseRelations"})
@Schema(description = "测试任务详情视图对象")
public class TestTaskDetailVO extends BaseVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 关联用例列表
     */
    @Schema(description = "关联用例列表")
    private List<TaskCaseVO> cases;
}
