package com.dwl.web.action;

import com.dwl.service.code_analysis.application.command.analysis.AdjustRiskLevelCommand;
import com.dwl.service.code_analysis.application.command.analysis.CreateRegressionTaskCommand;
import com.dwl.service.execution.application.command.node.RegisterExecNodeCommand;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 动作请求体反序列化测试
 * <p>
 * 动作分发器用 Jackson 把 payload 直接转成命令对象；命令类必须可被实例化，
 * 否则接口只会返回 400 而拿不到任何业务错误。
 *
 * @Author ByDWL
 */
class ActionPayloadDeserializationTest {

    /**
     * 与动作分发器使用同一种 Jackson 写法
     */
    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    /**
     * 注册执行节点命令应可反序列化
     */
    @Test
    void shouldDeserializeRegisterExecNodeCommand() {
        RegisterExecNodeCommand command = objectMapper.readValue("""
                {"nodeName":"node-01","nodeHost":"192.168.1.100","nodePort":4444,
                 "browserTypes":"chromium","maxConcurrent":2}
                """, RegisterExecNodeCommand.class);

        assertThat(command.getNodeName()).isEqualTo("node-01");
        assertThat(command.getNodeHost()).isEqualTo("192.168.1.100");
        assertThat(command.getNodePort()).isEqualTo(4444);
        assertThat(command.getBrowserTypes()).isEqualTo("chromium");
        assertThat(command.getMaxConcurrent()).isEqualTo(2);
    }

    /**
     * 调整风险等级命令应可反序列化
     */
    @Test
    void shouldDeserializeAdjustRiskLevelCommand() {
        AdjustRiskLevelCommand command = objectMapper.readValue("""
                {"analysisId":8,"riskLevelManual":"high","riskAdjustReason":"涉及核心认证链路"}
                """, AdjustRiskLevelCommand.class);

        assertThat(command.getAnalysisId()).isEqualTo(8L);
        assertThat(command.getRiskLevelManual()).isEqualTo("high");
        assertThat(command.getRiskAdjustReason()).isEqualTo("涉及核心认证链路");
    }

    /**
     * 生成回归任务命令应可反序列化
     */
    @Test
    void shouldDeserializeCreateRegressionTaskCommand() {
        CreateRegressionTaskCommand command = objectMapper.readValue("""
                {"analysisId":8,"taskName":"登录模块回归测试","caseIds":[1,2,3]}
                """, CreateRegressionTaskCommand.class);

        assertThat(command.getAnalysisId()).isEqualTo(8L);
        assertThat(command.getTaskName()).isEqualTo("登录模块回归测试");
        assertThat(command.getCaseIds()).containsExactly(1L, 2L, 3L);
    }
}
