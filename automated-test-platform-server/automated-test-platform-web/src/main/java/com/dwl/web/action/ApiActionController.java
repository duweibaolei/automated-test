package com.dwl.web.action;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.result.R;
import com.dwl.common.util.StringUtils;
import com.dwl.web.config.OpenActionLimitProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.multipart.support.StandardMultipartHttpServletRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import static com.dwl.common.constant.common.ActionConstant.*;

/**
 * 统一接口动作控制器
 * <p>
 * 普通业务共用一个认证入口；节点上传、产物读取和 Git 回调使用独立的开放动作入口，
 * 开放动作仍由节点令牌、存储键白名单或 HMAC 签名保证安全。
 *
 * @Author ByDWL
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "统一接口动作", description = """
        统一接口动作控制器
        
        普通业务共用一个认证入口；节点上传、产物读取和 Git 回调使用独立的开放动作入口，
        开放动作仍由节点令牌、存储键白名单或 HMAC 签名保证安全。
        """)
public class ApiActionController {

    /** 协作依赖：{@link ApiActionDispatcher} */
    private final ApiActionDispatcher actionDispatcher;
    /** 协作依赖：{@link ObjectMapper} */
    private final ObjectMapper objectMapper;
    /** 协作依赖：{@link OpenActionLimitProperties} */
    private final OpenActionLimitProperties openActionLimitProperties;

    /**
     * 执行普通 JSON 动作
     *
     * @param request 动作请求
     * @return 原动作返回值
     */
    @PostMapping(ACTION_PATH)
    @Operation(summary = "执行统一接口动作")
    public ResponseEntity<?> execute(@Valid @RequestBody ApiActionRequest request, HttpServletRequest httpRequest) {
        Map<String, String> query = queryParameters(httpRequest);
        if (Objects.nonNull(request.payload()) && request.payload().isObject()) {
            request.payload().properties().forEach(entry -> {
                JsonNode value = entry.getValue();
                if (value.isValueNode() && !value.isNull()) {
                    query.put(entry.getKey(), value.asString());
                }
            });
        }
        ApiActionContext context = new ApiActionContext(
                request.payload(), query, headers(httpRequest), null, null);
        return unwrap(actionDispatcher.dispatch(request.action(), context, false));
    }

    /**
     * 执行 multipart 动作，文件与普通表单字段按原参数名绑定
     *
     * @param action  动作编码
     * @param request multipart 请求
     * @return 原动作返回值
     */
    @PostMapping(value = ACTION_PATH, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "执行文件类接口动作")
    public ResponseEntity<?> executeMultipart(
            @RequestParam(ACTION_PARAM) String action,
            HttpServletRequest request) {
        ApiActionContext context = multipartContext(request);
        return unwrap(actionDispatcher.dispatch(action, context, false));
    }

    /**
     * 执行开放 JSON 动作，仅允许显式声明 open 的动作
     * <p>
     * 报文按 {@code atp.open-action.max-raw-body-bytes} 限长读取后反序列化，
     * 超出上限直接以 413 拒绝，避免匿名 JSON 入口把超大报文整体读入内存
     *
     * @param request 原始 HTTP 请求
     * @return 原动作返回值
     * @throws IOException 读取请求体失败
     */
    @PostMapping(value = OPEN_ACTION_PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "执行开放 JSON 动作")
    public ResponseEntity<?> executeOpenJson(HttpServletRequest request) throws IOException {
        long maxRawBodyBytes = openActionLimitProperties.getMaxRawBodyBytes();
        byte[] rawBytes = readRawBody(request, maxRawBodyBytes);
        if (Objects.isNull(rawBytes)) {
            return payloadTooLarge(maxRawBodyBytes);
        }
        ApiActionRequest actionRequest;
        try {
            actionRequest = objectMapper.readValue(rawBytes, ApiActionRequest.class);
        } catch (JacksonException exception) {
            return ResponseEntity.badRequest()
                    .body(R.fail(ErrorCode.BAD_REQUEST, "请求体不是合法 JSON"));
        }
        if (StringUtils.isNullOrEmpty(actionRequest.action())) {
            return ResponseEntity.badRequest()
                    .body(R.fail(ErrorCode.BAD_REQUEST, "接口动作不能为空"));
        }
        ApiActionContext context = new ApiActionContext(
                actionRequest.payload(), queryParameters(request), headers(request), null, null);
        return unwrap(actionDispatcher.dispatch(actionRequest.action(), context, true));
    }

    /**
     * 执行开放 multipart 动作
     *
     * @param action  动作编码
     * @param request multipart 请求
     * @return 原动作返回值
     */
    @PostMapping(value = OPEN_ACTION_PATH, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "执行开放文件动作")
    public ResponseEntity<?> executeOpenMultipart(
            @RequestParam(ACTION_PARAM) String action,
            HttpServletRequest request) {
        ApiActionContext context = multipartContext(request);
        return unwrap(actionDispatcher.dispatch(action, context, true));
    }

    /**
     * 以原始请求体执行开放动作，供 Git HMAC 回调使用
     * <p>
     * 报文按 {@code atp.open-action.max-raw-body-bytes} 限长读取，超出上限直接以 413 拒绝，
     * 避免匿名入口把超大报文整体读入内存。
     *
     * @param action  动作编码
     * @param request 原始 HTTP 请求
     * @return 原动作返回值
     * @throws IOException 读取请求体失败
     */
    @PostMapping(value = OPEN_ACTION_PATH, consumes = MediaType.ALL_VALUE)
    @Operation(summary = "执行开放原始报文动作")
    public ResponseEntity<?> executeOpenRaw(@RequestParam(ACTION_PARAM) String action, HttpServletRequest request)
            throws IOException {
        long maxRawBodyBytes = openActionLimitProperties.getMaxRawBodyBytes();
        byte[] rawBytes = readRawBody(request, maxRawBodyBytes);
        if (Objects.isNull(rawBytes)) {
            return payloadTooLarge(maxRawBodyBytes);
        }
        ApiActionContext context = new ApiActionContext(
                null, queryParameters(request), headers(request), null,
                new String(rawBytes, StandardCharsets.UTF_8));
        return unwrap(actionDispatcher.dispatch(action, context, true));
    }

    /**
     * 以查询参数执行开放 GET 动作，供执行产物读取使用
     *
     * @param action  动作编码
     * @param request HTTP 请求
     * @return 原动作文件响应
     */
    @GetMapping(OPEN_ACTION_PATH)
    @Operation(summary = "执行开放查询动作")
    public ResponseEntity<?> executeOpenGet(@RequestParam(ACTION_PARAM) String action, HttpServletRequest request) {
        ApiActionContext context = new ApiActionContext(
                null, queryParameters(request), headers(request), null, null);
        return unwrap(actionDispatcher.dispatch(action, context, true));
    }

    /**
     * 构造请求体超限的 413 响应
     *
     * @param maxRawBodyBytes 允许的最大字节数
     * @return 413 响应
     */
    private ResponseEntity<?> payloadTooLarge(long maxRawBodyBytes) {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
                .body(R.fail(ErrorCode.PAYLOAD_TOO_LARGE,
                        "请求体超过上限 " + maxRawBodyBytes + " 字节"));
    }

    /**
     * 构造 multipart 上下文，payload 同时承载普通表单字段
     *
     * @param request HTTP 请求
     * @return 动作上下文
     */
    private ApiActionContext multipartContext(HttpServletRequest request) {
        MultipartHttpServletRequest multipart = request instanceof MultipartHttpServletRequest multipartRequest
                ? multipartRequest : new StandardMultipartHttpServletRequest(request);
        Map<String, String> query = queryParameters(multipart);
        ObjectNode payload = objectMapper.createObjectNode();
        query.forEach(payload::put);
        return new ApiActionContext(payload, query, headers(request), multipart, null);
    }

    /**
     * 按上限读取原始请求体
     * <p>
     * 先按 Content-Length 快速拒绝，再在读取过程中累计判断，避免分块传输绕过长度声明；
     * 超过上限时返回 {@code null}，由调用方返回 413。
     *
     * @param request  HTTP 请求
     * @param maxBytes 允许的最大字节数
     * @return 原始报文字节；超过上限时为 {@code null}
     * @throws IOException 读取请求体失败
     */
    private byte[] readRawBody(HttpServletRequest request, long maxBytes) throws IOException {
        if (request.getContentLengthLong() > maxBytes) {
            return null;
        }
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (InputStream input = request.getInputStream()) {
            byte[] chunk = new byte[8192];
            int read;
            while ((read = input.read(chunk)) != -1) {
                if (buffer.size() + read > maxBytes) {
                    return null;
                }
                buffer.write(chunk, 0, read);
            }
        }
        return buffer.toByteArray();
    }

    /**
     * 读取 URL 与表单参数
     *
     * @param request HTTP 请求
     * @return 参数映射
     */
    private Map<String, String> queryParameters(HttpServletRequest request) {
        Map<String, String> query = new LinkedHashMap<>();
        request.getParameterMap().forEach((name, values) -> {
            if (Objects.nonNull(values) && values.length > 0) {
                query.put(name, values[0]);
            }
        });
        return query;
    }

    /**
     * 复制请求头
     *
     * @param request HTTP 请求
     * @return 请求头集合
     */
    private HttpHeaders headers(HttpServletRequest request) {
        HttpHeaders headers = new HttpHeaders();
        request.getHeaderNames().asIterator().forEachRemaining(name ->
                headers.add(name, request.getHeader(name)));
        return headers;
    }

    /**
     * 保留原 Controller 的响应类型
     *
     * @param result 原方法返回值
     * @return 响应对象
     */
    private ResponseEntity<?> unwrap(Object result) {
        if (result instanceof ResponseEntity<?> responseEntity) {
            return responseEntity;
        }
        if (result instanceof R<?> response) {
            return ResponseEntity.ok(response);
        }
        return ResponseEntity.ok(R.ok(result));
    }
}
