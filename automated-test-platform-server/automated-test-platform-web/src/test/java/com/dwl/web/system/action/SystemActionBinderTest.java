package com.dwl.web.system.action;

import com.dwl.service.system.application.command.user.ResetPasswordCommand;
import com.dwl.service.system.application.query.user.UserPageQuery;
import com.dwl.web.action.ActionPayloadBinder;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 系统管理动作参数转换器测试
 * <p>
 * 验证分页默认值与主资源 ID 在命令校验前写入。
 *
 * @Author ByDWL
 */
class SystemActionBinderTest {

    /**
     * 被测转换器
     */
    private SystemActionBinder binder;

    /**
     * 初始化 JSON 映射器和校验器
     */
    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = JsonMapper.builder().build();
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            binder = new SystemActionBinder(new ActionPayloadBinder(objectMapper, validator));
        }
    }

    @Test
    @DisplayName("分页数据缺省时补充第一页和每页十条")
    void bindPageShouldApplyDefaults() {
        SystemActionRequest request = new SystemActionRequest("user", "page", null, null, null);

        UserPageQuery query = binder.bindPage(request, UserPageQuery.class);

        assertEquals(1, query.getPageNum());
        assertEquals(10, query.getPageSize());
    }

    @Test
    @DisplayName("重置密码命令从动作主参数写入用户 ID")
    void bindWithIdShouldSetUserIdBeforeValidation() {
        SystemActionRequest request = new SystemActionRequest(
                "user", "reset_password", 9L, null,
                JsonMapper.builder().build().createObjectNode().put("newPassword", "new-password"));

        ResetPasswordCommand command = binder.bindWithId(
                request, ResetPasswordCommand.class, "userId");

        assertEquals(9L, command.getUserId());
        assertEquals("new-password", command.getNewPassword());
    }
}
