package com.dwl.web.action;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.result.R;
import com.dwl.web.config.OpenActionLimitProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 开放动作原始报文限长测试
 * <p>
 * 覆盖 {@code /api/open-actions} 原始报文与 JSON 两个入口的体积上限：
 * 未超限按原逻辑分发，超限直接返回 413 与 {@link ErrorCode#PAYLOAD_TOO_LARGE}，
 * 且不再进入动作分发；JSON 入口同时覆盖非法报文与空动作的 400 拒绝。
 *
 * @Author ByDWL
 */
class OpenActionRawBodyLimitTest {

    /**
     * 上限内报文按原逻辑分发
     *
     * @throws Exception 读取请求体失败
     */
    @Test
    @DisplayName("原始报文未超限时正常分发")
    void dispatchWhenWithinLimit() throws Exception {
        ApiActionDispatcher dispatcher = mock(ApiActionDispatcher.class);
        when(dispatcher.dispatch(any(), any(), any(), anyBoolean())).thenReturn(R.ok("ok"));
        ApiActionController controller = controller(dispatcher, 32L);

        ResponseEntity<?> response = controller.executeOpenRaw("gitWebhook.receive", rawRequest("{\"a\":1}"));

        assertEquals(200, response.getStatusCode().value());
        verify(dispatcher).dispatch(eq("atp"), eq("gitWebhook.receive"), any(), eq(true));
    }

    /**
     * 声明长度超限时直接拒绝
     *
     * @throws Exception 读取请求体失败
     */
    @Test
    @DisplayName("声明长度超过上限返回 413 且不分发")
    void rejectWhenContentLengthExceedsLimit() throws Exception {
        ApiActionDispatcher dispatcher = mock(ApiActionDispatcher.class);
        ApiActionController controller = controller(dispatcher, 8L);

        assertPayloadTooLarge(controller.executeOpenRaw("gitWebhook.receive", rawRequest("{\"payload\":\"0123456789\"}")));
        verify(dispatcher, never()).dispatch(any(), any(), any(), anyBoolean());
    }

    /**
     * 未声明长度时按读取过程累计判断
     *
     * @throws Exception 读取请求体失败
     */
    @Test
    @DisplayName("未声明长度但实际超出上限返回 413 且不分发")
    void rejectWhenBodyExceedsLimitWithoutContentLength() throws Exception {
        ApiActionDispatcher dispatcher = mock(ApiActionDispatcher.class);
        ApiActionController controller = controller(dispatcher, 8L);
        MockHttpServletRequest request = new MockHttpServletRequest() {
            @Override
            public long getContentLengthLong() {
                return -1L;
            }
        };
        request.setContent("0123456789".getBytes(StandardCharsets.UTF_8));
        request.setMethod("POST");

        assertPayloadTooLarge(controller.executeOpenRaw("gitWebhook.receive", request));
        verify(dispatcher, never()).dispatch(any(), any(), any(), anyBoolean());
    }

    /**
     * JSON 入口上限内正常反序列化并分发
     *
     * @throws Exception 读取请求体失败
     */
    @Test
    @DisplayName("JSON 入口未超限时正常反序列化并分发")
    void dispatchJsonWhenWithinLimit() throws Exception {
        ApiActionDispatcher dispatcher = mock(ApiActionDispatcher.class);
        when(dispatcher.dispatch(any(), any(), any(), anyBoolean())).thenReturn(R.ok("ok"));
        ApiActionController controller = controller(dispatcher, 64L);

        ResponseEntity<?> response = controller.executeOpenJson(jsonRequest("{\"action\":\"gitWebhook.receive\",\"payload\":{}}"));

        assertEquals(200, response.getStatusCode().value());
        verify(dispatcher).dispatch(eq("atp"), eq("gitWebhook.receive"), any(), eq(true));
    }

    /**
     * JSON 入口声明长度超限时返回 413 且不分发
     *
     * @throws Exception 读取请求体失败
     */
    @Test
    @DisplayName("JSON 入口声明长度超限返回 413 且不分发")
    void rejectJsonWhenContentLengthExceedsLimit() throws Exception {
        ApiActionDispatcher dispatcher = mock(ApiActionDispatcher.class);
        ApiActionController controller = controller(dispatcher, 8L);

        ResponseEntity<?> response = controller.executeOpenJson(
                jsonRequest("{\"action\":\"gitWebhook.receive\",\"payload\":{\"data\":\"0123456789\"}}"));

        assertPayloadTooLarge(response);
        verify(dispatcher, never()).dispatch(any(), any(), any(), anyBoolean());
    }

    /**
     * JSON 入口未声明长度但实际超出上限时返回 413 且不分发
     *
     * @throws Exception 读取请求体失败
     */
    @Test
    @DisplayName("JSON 入口未声明长度但实际超限返回 413 且不分发")
    void rejectJsonWhenBodyExceedsLimitWithoutContentLength() throws Exception {
        ApiActionDispatcher dispatcher = mock(ApiActionDispatcher.class);
        ApiActionController controller = controller(dispatcher, 8L);
        MockHttpServletRequest request = new MockHttpServletRequest() {
            @Override
            public long getContentLengthLong() {
                return -1L;
            }
        };
        request.setContent("{\"action\":\"gitWebhook.receive\",\"payload\":{\"data\":\"0123456789\"}}"
                .getBytes(StandardCharsets.UTF_8));
        request.setContentType("application/json");
        request.setMethod("POST");

        assertPayloadTooLarge(controller.executeOpenJson(request));
        verify(dispatcher, never()).dispatch(any(), any(), any(), anyBoolean());
    }

    /**
     * JSON 入口非法报文返回 400 且不分发
     *
     * @throws Exception 读取请求体失败
     */
    @Test
    @DisplayName("JSON 入口非法报文返回 400 且不分发")
    void rejectJsonWhenBodyIsNotValidJson() throws Exception {
        ApiActionDispatcher dispatcher = mock(ApiActionDispatcher.class);
        ApiActionController controller = controller(dispatcher, 64L);

        ResponseEntity<?> response = controller.executeOpenJson(jsonRequest("not-a-json"));

        assertEquals(400, response.getStatusCode().value());
        R<?> body = assertInstanceOf(R.class, response.getBody());
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), body.getCode());
        verify(dispatcher, never()).dispatch(any(), any(), any(), anyBoolean());
    }

    /**
     * JSON 入口动作编码为空返回 400 且不分发
     *
     * @throws Exception 读取请求体失败
     */
    @Test
    @DisplayName("JSON 入口动作编码为空返回 400 且不分发")
    void rejectJsonWhenActionMissing() throws Exception {
        ApiActionDispatcher dispatcher = mock(ApiActionDispatcher.class);
        ApiActionController controller = controller(dispatcher, 64L);

        ResponseEntity<?> response = controller.executeOpenJson(jsonRequest("{\"payload\":{}}"));

        assertEquals(400, response.getStatusCode().value());
        R<?> body = assertInstanceOf(R.class, response.getBody());
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), body.getCode());
        verify(dispatcher, never()).dispatch(any(), any(), any(), anyBoolean());
    }

    /**
     * 组装被测控制器
     *
     * @param dispatcher 动作分发器模拟对象
     * @param maxBytes   原始报文上限字节数
     * @return 控制器实例
     */
    private ApiActionController controller(ApiActionDispatcher dispatcher, long maxBytes) {
        OpenActionLimitProperties properties = new OpenActionLimitProperties();
        properties.setMaxRawBodyBytes(maxBytes);
        return new ApiActionController(dispatcher, new ObjectMapper(), properties);
    }

    /**
     * 构造携带原始报文的请求
     *
     * @param body 报文体
     * @return HTTP 请求
     */
    private MockHttpServletRequest rawRequest(String body) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        request.setContentType("application/json");
        request.setMethod("POST");
        return request;
    }

    /**
     * 构造携带 JSON 报文的请求
     *
     * @param body JSON 报文体
     * @return HTTP 请求
     */
    private MockHttpServletRequest jsonRequest(String body) {
        return rawRequest(body);
    }

    /**
     * 断言返回 413 与请求体超限错误码
     *
     * @param response 控制器响应
     */
    private void assertPayloadTooLarge(ResponseEntity<?> response) {
        assertEquals(413, response.getStatusCode().value());
        R<?> body = assertInstanceOf(R.class, response.getBody());
        assertEquals(ErrorCode.PAYLOAD_TOO_LARGE.getCode(), body.getCode());
    }
}
