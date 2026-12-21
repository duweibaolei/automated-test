package com.dwl.web.execution.controller;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.service.execution.application.service.task.TaskExecutionApplicationService;
import com.dwl.service.execution.application.vo.artifact.ArtifactUrlVO;
import com.dwl.service.execution.config.ExecutionProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static com.dwl.common.constant.execution.ExecutionConstant.LEGACY_PUBLIC_NODE_TOKEN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 执行产物上传令牌校验测试
 * <p>
 * 覆盖公开默认令牌与错误令牌必须返回 403，配置令牌正确时正常委派上传。
 *
 * @Author ByDWL
 */
class ExecutionArtifactControllerTokenTest {

    /**
     * 用公开默认令牌调用上传返回 403
     */
    @Test
    @DisplayName("使用公开默认令牌上传返回 403")
    void rejectPublicDefaultToken() {
        TaskExecutionApplicationService service = mock(TaskExecutionApplicationService.class);
        ExecutionArtifactController controller = controller(service, "node-token-from-env");

        BusinessException error = assertThrows(BusinessException.class,
                () -> controller.upload(1L, LEGACY_PUBLIC_NODE_TOKEN, "screenshot", file()));

        assertEquals(ErrorCode.FORBIDDEN, error.getErrorCode());
        verify(service, never()).storeArtifact(anyLong(), any(), any(), any());
    }

    /**
     * 令牌缺失时返回 403
     */
    @Test
    @DisplayName("未携带节点令牌上传返回 403")
    void rejectMissingToken() {
        ExecutionArtifactController controller = controller(mock(TaskExecutionApplicationService.class),
                "node-token-from-env");

        BusinessException error = assertThrows(BusinessException.class,
                () -> controller.upload(1L, null, "screenshot", file()));

        assertEquals(ErrorCode.FORBIDDEN, error.getErrorCode());
    }

    /**
     * 令牌正确时委派上传
     */
    @Test
    @DisplayName("节点令牌正确时正常上传")
    void acceptConfiguredToken() throws Exception {
        TaskExecutionApplicationService service = mock(TaskExecutionApplicationService.class);
        ArtifactUrlVO url = new ArtifactUrlVO();
        when(service.storeArtifact(anyLong(), any(), any(), any())).thenReturn(url);
        ExecutionArtifactController controller = controller(service, "node-token-from-env");

        assertEquals(url, controller.upload(1L, "node-token-from-env", "screenshot", file()).getData());
        verify(service).storeArtifact(eq(1L), eq("screenshot"), any(), any());
    }

    /**
     * 组装被测控制器
     *
     * @param service   执行应用服务模拟对象
     * @param nodeToken 配置的节点令牌
     * @return 控制器实例
     */
    private ExecutionArtifactController controller(TaskExecutionApplicationService service, String nodeToken) {
        ExecutionProperties properties = new ExecutionProperties();
        ExecutionProperties.Artifact artifact = new ExecutionProperties.Artifact();
        artifact.setNodeToken(nodeToken);
        properties.setArtifact(artifact);
        return new ExecutionArtifactController(service, properties);
    }

    /**
     * 构造上传文件
     *
     * @return 模拟上传文件
     */
    private MockMultipartFile file() {
        return new MockMultipartFile("file", "shot.png", "image/png", new byte[]{1, 2, 3});
    }
}
