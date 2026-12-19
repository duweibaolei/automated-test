package com.dwl.mq.execution.message;

import com.dwl.model.domain.execution.port.context.ExecutableStep;
import com.dwl.model.domain.execution.port.result.ExecutionVariable;
import com.dwl.model.domain.execution.port.task.TaskExecutionCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 任务执行消息转换测试
 *
 * @Author ByDWL
 */
@Schema(description = "任务执行消息转换测试")
class TaskExecuteMessageTest {

    /**
     * 验证执行指令的同名字段与步骤字段完整复制
     */
    @Test
    void shouldCopyCommandAndStepFields() {
        ExecutableStep step = new ExecutableStep(2, 1001L, "click", "#submit",
                "assertVisible", "true", 5000, "提交",
                "css", "#submit", "xpath", "//button");
        ExecutionVariable variable = new ExecutionVariable("TOKEN", "secret", true);
        TaskExecutionCommand command = new TaskExecutionCommand(
                11L, 12L, 13L, "CASE-001", "提交用例", 14L, "chromium", 0,
                List.of(step), 2, "test", "测试环境", "https://example.com",
                List.of(variable), "前置条件", 15L, "数据集", Map.of("username", "tester"),
                List.of("上下文告警"));

        TaskExecuteMessage message = TaskExecuteMessage.from(command);

        assertThat(message.getTaskId()).isEqualTo(11L);
        assertThat(message.getExecutionId()).isEqualTo(12L);
        assertThat(message.getCaseId()).isEqualTo(13L);
        assertThat(message.getCaseNo()).isEqualTo("CASE-001");
        assertThat(message.getCaseName()).isEqualTo("提交用例");
        assertThat(message.getEnvId()).isEqualTo(14L);
        assertThat(message.getBrowserType()).isEqualTo("chromium");
        assertThat(message.getRetryIndex()).isZero();
        assertThat(message.getSchemaVersion()).isEqualTo(2);
        assertThat(message.getEnvCode()).isEqualTo("test");
        assertThat(message.getEnvName()).isEqualTo("测试环境");
        assertThat(message.getBaseUrl()).isEqualTo("https://example.com");
        assertThat(message.getVariables()).containsExactly(variable);
        assertThat(message.getPreCondition()).isEqualTo("前置条件");
        assertThat(message.getDataSetId()).isEqualTo(15L);
        assertThat(message.getDataSetName()).isEqualTo("数据集");
        assertThat(message.getCaseData()).containsEntry("username", "tester");
        assertThat(message.getContextWarnings()).containsExactly("上下文告警");
        assertThat(message.getSteps()).singleElement().satisfies(stepMessage -> {
            assertThat(stepMessage.getStepOrder()).isEqualTo(2);
            assertThat(stepMessage.getElementId()).isEqualTo(1001L);
            assertThat(stepMessage.getActionType()).isEqualTo("click");
            assertThat(stepMessage.getActionValue()).isEqualTo("#submit");
            assertThat(stepMessage.getAssertType()).isEqualTo("assertVisible");
            assertThat(stepMessage.getAssertValue()).isEqualTo("true");
            assertThat(stepMessage.getWaitTimeout()).isEqualTo(5000);
            assertThat(stepMessage.getDescription()).isEqualTo("提交");
            assertThat(stepMessage.getLocatorType()).isEqualTo("css");
            assertThat(stepMessage.getLocatorValue()).isEqualTo("#submit");
            assertThat(stepMessage.getBackupLocatorType()).isEqualTo("xpath");
            assertThat(stepMessage.getBackupLocatorValue()).isEqualTo("//button");
        });
    }

    /**
     * 验证可选上下文为空时转换为空集合
     */
    @Test
    void shouldUseEmptyCollectionsWhenCommandContextIsNull() {
        TaskExecutionCommand command = new TaskExecutionCommand(
                11L, 12L, 13L, "CASE-001", "提交用例", 14L, "chromium", 0,
                null, 2, null, null, null, null, null, null, null, null, null);

        TaskExecuteMessage message = TaskExecuteMessage.from(command);

        assertThat(message.getSteps()).isEmpty();
        assertThat(message.getVariables()).isEmpty();
        assertThat(message.getCaseData()).isEmpty();
        assertThat(message.getContextWarnings()).isEmpty();
    }
}
