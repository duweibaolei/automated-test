package com.dwl.web.action.openapi;

import com.dwl.common.constant.common.ActionConstant;
import com.dwl.web.action.ActionParameter;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.converter.ResolvedSchema;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.*;
import io.swagger.v3.oas.models.parameters.RequestBody;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE;

/**
 * 接口动作文档模型工厂
 * <p>
 * 按动作参数定义构造统一动作协议的请求体模型，并登记引用的出入参模型；
 * 实际调用入口与路径说明由 {@link ApiActionOpenApiCustomizer} 负责
 *
 * @Author ByDWL
 */
@Component
public class ApiActionSchemaFactory {

    /**
     * 补齐请求体说明，JSON 动作使用 action + payload 结构，文件动作使用 multipart 结构
     *
     * @param operation  接口说明
     * @param components 文档模型集合
     * @param action     动作编码
     * @param parameters 动作参数定义
     */
    public void applyRequestBody(Operation operation, Components components, String action,
                                 List<ActionParameter> parameters) {
        List<ActionParameter> bodyParameters = parameters.stream()
                .filter(item -> item.source() == ActionParameter.Source.BODY).toList();
        List<ActionParameter> fileParameters = parameters.stream()
                .filter(item -> item.source() == ActionParameter.Source.FILE).toList();
        if (bodyParameters.isEmpty() && fileParameters.isEmpty()) {
            return;
        }
        Content content = new Content();
        if (!bodyParameters.isEmpty()) {
            content.addMediaType(APPLICATION_JSON_VALUE,
                    new MediaType().schema(jsonBodySchema(components, action, bodyParameters)));
        }
        if (!fileParameters.isEmpty()) {
            content.addMediaType(MULTIPART_FORM_DATA_VALUE,
                    new MediaType().schema(fileBodySchema(fileParameters)));
        }
        RequestBody requestBody = new RequestBody();
        requestBody.setRequired(true);
        requestBody.setContent(content);
        operation.setRequestBody(requestBody);
    }

    /**
     * 构造 JSON 请求体模型：action 固定为动作编码，payload 为动作命令对象
     *
     * @param components     文档模型集合
     * @param action         动作编码
     * @param bodyParameters 请求体参数定义
     * @return 请求体模型
     */
    private Schema<?> jsonBodySchema(Components components, String action,
                                     List<ActionParameter> bodyParameters) {
        ObjectSchema schema = new ObjectSchema();
        schema.setDescription("统一动作请求体：action 固定为动作编码，payload 为动作参数");
        StringSchema actionSchema = new StringSchema();
        actionSchema.setEnum(List.of(action));
        actionSchema.setDescription("动作编码");
        schema.addProperty(ActionConstant.ACTION_PARAM, actionSchema);
        if (bodyParameters.size() == 1) {
            schema.addProperty(ActionConstant.PAYLOAD_PARAM, bodySchema(components, bodyParameters.getFirst()));
        } else {
            ObjectSchema payload = new ObjectSchema();
            bodyParameters.forEach(item -> payload.addProperty(item.name(), bodySchema(components, item)));
            schema.addProperty(ActionConstant.PAYLOAD_PARAM, payload);
        }
        schema.setRequired(List.of(ActionConstant.ACTION_PARAM, ActionConstant.PAYLOAD_PARAM));
        return schema;
    }

    /**
     * 解析单个请求体参数的对象模型，并登记引用模型
     *
     * @param components      文档模型集合
     * @param actionParameter 请求体参数定义
     * @return 参数模型
     */
    private Schema<?> bodySchema(Components components, ActionParameter actionParameter) {
        Class<?> type = actionParameter.parameter().getType();
        ResolvedSchema resolved = ModelConverters.getInstance().readAllAsResolvedSchema(type);
        if (Objects.isNull(resolved)) {
            return schemaOf(type);
        }
        if (Objects.nonNull(resolved.referencedSchemas)) {
            resolved.referencedSchemas.forEach((name, schema) -> addSchema(components, name, schema));
        }
        return Objects.isNull(resolved.schema) ? schemaOf(type) : resolved.schema;
    }

    /**
     * 构造文件上传请求体模型
     *
     * @param fileParameters 文件参数定义
     * @return 请求体模型
     */
    private Schema<?> fileBodySchema(List<ActionParameter> fileParameters) {
        ObjectSchema schema = new ObjectSchema();
        schema.setDescription("文件上传请求体：字段名与文件参数名一致");
        fileParameters.forEach(item -> {
            StringSchema fileSchema = new StringSchema();
            fileSchema.setFormat("binary");
            schema.addProperty(item.name(), fileSchema);
        });
        return schema;
    }

    /**
     * 登记引用模型，已存在的同名模型不覆盖
     *
     * @param components 文档模型集合
     * @param name       模型名
     * @param schema     模型定义
     */
    @SuppressWarnings({"rawtypes"})
    private void addSchema(Components components, String name, Schema<?> schema) {
        Map<String, Schema> schemas = components.getSchemas();
        if (Objects.isNull(schemas) || !schemas.containsKey(name)) {
            components.addSchemas(name, schema);
        }
    }

    /**
     * 简单类型到文档模型的映射，其余类型按字符串描述
     *
     * @param type 参数类型
     * @return 文档模型
     */
    public Schema<?> schemaOf(Class<?> type) {
        if (Integer.class.equals(type) || int.class.equals(type)) {
            return new IntegerSchema();
        }
        if (Long.class.equals(type) || long.class.equals(type)) {
            IntegerSchema schema = new IntegerSchema();
            schema.setFormat("int64");
            return schema;
        }
        if (Boolean.class.equals(type) || boolean.class.equals(type)) {
            return new BooleanSchema();
        }
        if (Double.class.equals(type) || double.class.equals(type)
                || Float.class.equals(type) || float.class.equals(type)) {
            return new NumberSchema();
        }
        return new StringSchema();
    }
}
