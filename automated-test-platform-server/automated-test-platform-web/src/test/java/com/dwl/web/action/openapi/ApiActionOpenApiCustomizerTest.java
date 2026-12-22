package com.dwl.web.action.openapi;

import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiActionRegistry;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 接口动作 OpenAPI 定制器测试
 * <p>
 * 校验动作提供器的方法按统一动作协议出现在文档路径中，并携带动作编码与请求体模型。
 *
 * @Author ByDWL
 */
class ApiActionOpenApiCustomizerTest {

    private final ApiActionOpenApiCustomizer customizer = new ApiActionOpenApiCustomizer(
            new ApiActionRegistry(List.of(new DocActionProvider())), new ApiActionSchemaFactory());

    @Test
    @DisplayName("动作方法按统一协议写入文档路径")
    void shouldAppendActionPaths() {
        OpenAPI openApi = new OpenAPI();

        customizer.customise(openApi);

        PathItem pathItem = openApi.getPaths().get("/api/atp/actions/doc.page");
        assertThat(pathItem).isNotNull();
        Operation operation = pathItem.getPost();
        assertThat(operation.getSummary()).isEqualTo("演示分页查询");
        assertThat(operation.getExtensions()).containsEntry("x-action", "doc.page");
        assertThat(operation.getExtensions()).containsEntry("x-module", "atp");
        assertThat(operation.getTags()).containsExactly("演示动作");
        assertThat(operation.getRequestBody()).isNotNull();
        assertThat(openApi.getComponents().getSchemas()).containsKey("DocQuery");
    }

    /**
     * 测试用动作提供器
     *
     * @Author ByDWL
     */
    @ApiDomain(resource = "doc")
    @Tag(name = "演示动作")
    static class DocActionProvider implements ApiActionProvider {

        /**
         * 演示分页查询
         *
         * @param query 查询条件
         * @return 查询条件
         */
        @ApiAction("page")
        @io.swagger.v3.oas.annotations.Operation(summary = "演示分页查询")
        public DocQuery page(DocQuery query) {
            return query;
        }
    }

    /**
     * 测试用查询条件
     *
     * @param keyword 关键字
     * @Author ByDWL
     */
    record DocQuery(String keyword) {
    }
}
