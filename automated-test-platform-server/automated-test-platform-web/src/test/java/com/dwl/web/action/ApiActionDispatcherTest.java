package com.dwl.web.action;

import com.dwl.common.constant.common.ActionConstant;
import com.dwl.common.exception.BusinessException;
import com.dwl.service.test_management.application.command.testcase.DeleteTestCaseCommand;
import com.dwl.service.test_management.application.service.testcase.crud.TestCaseCommandService;
import com.dwl.service.test_management.application.service.testcase.crud.TestCaseQueryService;
import com.dwl.service.test_management.application.service.testcase.generation.TestCaseGenerationService;
import com.dwl.service.test_management.application.service.testcase.relation.TestCaseRelationService;
import com.dwl.service.test_management.application.service.testcase.relation.TestCaseTagService;
import com.dwl.service.test_management.application.service.testcase.step.TestCaseStepService;
import com.dwl.service.test_management.application.service.testcase.version.TestCaseVersionService;
import com.dwl.web.test_management.controller.TestCaseCommandActionProvider;
import com.dwl.web.test_management.controller.TestCaseQueryActionProvider;
import com.dwl.web.test_management.controller.TestCaseRelationActionProvider;
import com.dwl.web.test_management.controller.TestCaseStepActionProvider;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

/**
 * 接口动作分发器测试
 * <p>
 * 验证统一入口的参数绑定、必填校验、未知动作和测试用例动作注册。
 *
 * @Author ByDWL
 */
class ApiActionDispatcherTest {

    private ObjectMapper objectMapper;
    private ValidatorFactory validatorFactory;
    private Validator validator;
    private ActionPayloadBinder payloadBinder;

    @BeforeEach
    void setUp() {
        objectMapper = JsonMapper.builder().build();
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
        payloadBinder = new ActionPayloadBinder(objectMapper, validator);
    }

    @AfterEach
    void tearDown() {
        validatorFactory.close();
    }

    @Test
    void shouldBindQueryParametersAndInvokeAction() {
        ApiActionDispatcher dispatcher = dispatcher(new EchoActionProvider());
        ApiActionContext context = context(null, Map.of("id", "123"));

        Object result = dispatcher.dispatch("echo.get", context, false);

        assertEquals("123", result);
    }

    @Test
    void shouldBindSingleCommandAndValidateIt() {
        ApiActionDispatcher dispatcher = dispatcher(new EchoActionProvider());

        assertThrows(ConstraintViolationException.class, () -> dispatcher.dispatch(
                "echo.save", context(objectMapper.readTree("{}"), Map.of()), false));
    }

    @Test
    void shouldBindRequestParamAndBodyCommandTogether() {
        ApiActionDispatcher dispatcher = dispatcher(new EchoActionProvider());
        JsonNode payload = objectMapper.readTree("{\"taskName\":\"回归任务\"}");

        Object result = dispatcher.dispatch(
                "echo.update", context(payload, Map.of("id", "123")), false);

        assertEquals("123:回归任务", result);
    }

    @Test
    void shouldRejectUnknownAction() {
        ApiActionDispatcher dispatcher = dispatcher(new EchoActionProvider());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> dispatcher.dispatch("echo.missing", context(null, Map.of()), false));

        assertEquals(400, exception.getCode());
    }

    @Test
    void shouldRegisterAllTestCaseActions() {
        TestCaseQueryService queryService = mock(TestCaseQueryService.class);
        TestCaseStepService stepService = mock(TestCaseStepService.class);
        TestCaseVersionService versionService = mock(TestCaseVersionService.class);
        TestCaseCommandService commandService = mock(TestCaseCommandService.class);
        TestCaseGenerationService generationService = mock(TestCaseGenerationService.class);
        TestCaseTagService tagService = mock(TestCaseTagService.class);
        TestCaseRelationService relationService = mock(TestCaseRelationService.class);
        ApiActionRegistry registry = new ApiActionRegistry(List.of(
                new TestCaseQueryActionProvider(queryService, stepService, versionService),
                new TestCaseCommandActionProvider(commandService, generationService),
                new TestCaseRelationActionProvider(tagService, relationService, payloadBinder),
                new TestCaseStepActionProvider(stepService, versionService, payloadBinder)));
        List<String> actions = List.of(
                "page", "detail", "generate", "merge-generated", "create", "update", "delete",
                "relation", "step", "list-steps", "list-versions", "rollbackVersion");

        for (String action : actions) {
            ActionDefinition definition = registry.find("testCase." + action);
            assertEquals(ActionConstant.MODULE_TEST_MANAGEMENT, definition.module());
        }
    }

    @Test
    void shouldRejectDuplicateActionAcrossModules() {
        assertThrows(IllegalStateException.class, () -> new ApiActionRegistry(List.of(
                new EchoActionProvider(), new DuplicateEchoActionProvider())));
    }

    /**
     * 创建调用上下文
     *
     * @param payload JSON 参数
     * @param query   查询参数
     * @return 调用上下文
     */
    private ApiActionContext context(JsonNode payload, Map<String, String> query) {
        return new ApiActionContext(payload, new HashMap<>(query), new HttpHeaders(), null, null);
    }

    /**
     * 创建分发器
     *
     * @param provider 动作提供器
     * @return 分发器
     */
    private ApiActionDispatcher dispatcher(ApiActionProvider provider) {
        return new ApiActionDispatcher(new ApiActionRegistry(List.of(provider)), payloadBinder, validator);
    }

    /**
     * 测试用动作提供器
     *
     * @Author ByDWL
     */
    @ApiDomain(resource = "echo")
    static class EchoActionProvider implements ApiActionProvider {

        /**
         * 按 ID 查询
         *
         * @param id 用例 ID
         * @return 用例 ID
         */
        @ApiAction
        public String get(Long id) {
            return String.valueOf(id);
        }

        /**
         * 保存命令
         *
         * @param command 删除命令
         */
        @ApiAction
        public void save(DeleteTestCaseCommand command) {
        }

        /**
         * 同时接收简单参数与请求体命令
         *
         * @param id      任务 ID
         * @param command 更新命令
         * @return 绑定后的任务信息
         */
        @ApiAction
        public String update(
                @RequestParam Long id,
                @RequestBody EchoUpdateCommand command) {
            return id + ":" + command.taskName();
        }
    }

    /**
     * 测试用跨模块重复动作提供器
     *
     * @Author ByDWL
     */
    @ApiDomain(code = ActionConstant.MODULE_EXECUTION, resource = "echo")
    static class DuplicateEchoActionProvider implements ApiActionProvider {

        /**
         * 与 echo.get 冲突的动作
         *
         * @return 固定值
         */
        @ApiAction
        public String get() {
            return "duplicate";
        }
    }

    /**
     * 测试用更新命令
     *
     * @param taskName 任务名称
     * @Author ByDWL
     */
    record EchoUpdateCommand(String taskName) {
    }
}
