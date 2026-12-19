package com.dwl.common.util.json;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * JSON 编解码工具
 * <p>
 * 统一维护进程内共享的 ObjectMapper 实例，业务代码不再各自创建；
 * 三个实例分别对应默认严格解码、忽略未知字段的宽松解码与忽略未知字段且不输出空值的请求体编码
 *
 * @Author ByDWL
 */
@Schema(description = """
        JSON 编解码工具
        
        统一维护进程内共享的 ObjectMapper 实例，业务代码不再各自创建；
        三个实例分别对应默认严格解码、忽略未知字段的宽松解码与忽略未知字段且不输出空值的请求体编码
        """)
public final class JsonUtils {

    /**
     * 默认编解码器，与 Jackson 默认配置一致
     */
    private static final ObjectMapper DEFAULT_MAPPER = new ObjectMapper();

    /**
     * 宽松编解码器，忽略未知字段，用于 MQ 消息与外部 JSON 读取
     */
    private static final ObjectMapper LENIENT_MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    /**
     * 请求体编解码器，忽略未知字段且不输出空值，用于调用外部 AI 服务
     */
    private static final ObjectMapper NON_NULL_MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(JsonInclude.Include.NON_NULL))
            .build();

    private JsonUtils() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 获取默认编解码器
     *
     * @return 与 Jackson 默认配置一致的共享编解码器
     */
    public static ObjectMapper defaultMapper() {
        return DEFAULT_MAPPER;
    }

    /**
     * 获取宽松编解码器
     *
     * @return 忽略未知字段的共享编解码器
     */
    public static ObjectMapper lenientMapper() {
        return LENIENT_MAPPER;
    }

    /**
     * 获取请求体编解码器
     *
     * @return 忽略未知字段且不输出空值的共享编解码器
     */
    public static ObjectMapper nonNullMapper() {
        return NON_NULL_MAPPER;
    }
}
