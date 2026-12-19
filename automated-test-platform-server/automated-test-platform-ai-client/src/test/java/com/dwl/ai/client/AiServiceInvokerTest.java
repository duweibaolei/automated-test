package com.dwl.ai.client;

import com.dwl.ai.client.config.AiServiceProperties;
import com.dwl.ai.client.dto.AiHealthResult;
import com.dwl.ai.client.dto.risk.RiskAssessmentRequest;
import com.dwl.common.util.json.JsonUtils;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static com.dwl.common.constant.ai.AiServiceConstant.SERVICE_TOKEN_HEADER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * AI 服务客户端服务间鉴权请求头测试
 *
 * @Author ByDWL
 */
class AiServiceInvokerTest {

    /**
     * 构造指定令牌配置的客户端
     *
     * @param builder RestClient 构建器
     * @param token   服务间鉴权令牌
     * @return AI 服务客户端
     */
    private static HttpAiServiceClient clientWithToken(RestClient.Builder builder, String token) {
        AiServiceProperties properties = new AiServiceProperties();
        properties.setUrl("http://localhost:8000");
        properties.setToken(token);
        return new HttpAiServiceClient(properties, builder.build(), JsonUtils.nonNullMapper());
    }

    /**
     * 健康检查响应体
     *
     * @return JSON 响应体
     */
    private static String healthBody() {
        return "{\"code\":200,\"message\":\"成功\",\"data\":{\"status\":\"UP\","
                + "\"version\":\"1.0.0\",\"llmMode\":\"mock\"}}";
    }

    /**
     * 配置令牌后 GET 请求应携带 X-ATP-Token
     */
    @Test
    void shouldSendServiceTokenOnGet() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        HttpAiServiceClient client = clientWithToken(builder, "0123456789abcdef");

        server.expect(requestTo("http://localhost:8000/api/health"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(SERVICE_TOKEN_HEADER, "0123456789abcdef"))
                .andRespond(withSuccess(healthBody(), MediaType.APPLICATION_JSON));

        AiHealthResult result = client.health();

        assertThat(result.getStatus()).isEqualTo("UP");
        server.verify();
    }

    /**
     * 配置令牌后 POST 请求应携带 X-ATP-Token，且令牌两端空白被去除
     */
    @Test
    void shouldSendServiceTokenOnPost() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        HttpAiServiceClient client = clientWithToken(builder, "  0123456789abcdef  ");

        server.expect(requestTo("http://localhost:8000/api/risk-assessment"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(SERVICE_TOKEN_HEADER, "0123456789abcdef"))
                .andRespond(withSuccess("{\"code\":200,\"message\":\"成功\",\"data\":{}}",
                        MediaType.APPLICATION_JSON));

        client.assessRisk(new RiskAssessmentRequest());

        server.verify();
    }

    /**
     * 未配置令牌时不发送鉴权请求头，与 AI 服务回环匿名规则一致
     */
    @Test
    void shouldNotSendServiceTokenWhenBlank() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        HttpAiServiceClient client = clientWithToken(builder, "");

        server.expect(requestTo("http://localhost:8000/api/health"))
                .andExpect(request -> assertThat(
                        request.getHeaders().getFirst(SERVICE_TOKEN_HEADER)).isNull())
                .andRespond(withSuccess(healthBody(), MediaType.APPLICATION_JSON));

        client.health();

        server.verify();
    }
}
