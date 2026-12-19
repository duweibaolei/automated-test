package com.dwl.web.action.openapi;

import com.dwl.common.constant.common.ActionConstant;
import com.dwl.common.util.StringUtils;
import com.dwl.web.action.ActionDefinition;
import com.dwl.web.action.ActionParameter;
import com.dwl.web.action.ApiActionRegistry;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.converter.ResolvedSchema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.media.*;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE;

/**
 * 接口动作 OpenAPI 定制器
 * <p>
 * 动作提供器的方法不承载 HTTP 映射，springdoc 无法按控制器扫描到，这里在文档生成阶段
 * 按动作注册表补齐动作路径、出入参与响应说明；实际调用入口仍为统一动作协议，对外契约不变。
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class ApiActionOpenApiCustomizer implements OpenApiCustomizer {

    /**
     * 文档中动作请求体固定字段：动作编码
     */
    private static final String ACTION_FIELD = ActionConstant.ACTION_PARAM;

    /**
     * 动作提供器未声明 @Tag 时使用的分组名
     */
    private static final String DEFAULT_TAG = "统一接口动作";

    private final ApiActionRegistry apiActionRegistry;

    /**
     * 在文档生成阶段补齐全部已注册动作
     *
     * @param openApi 待输出的 OpenAPI 文档
     */
    @Override
    public void customise(OpenAPI openApi) {
        Paths paths = Objects.isNull(openApi.getPaths()) ? new Paths() : openApi.getPaths();
        Components components = Objects.isNull(openApi.getComponents())
                ? new Components() : openApi.getComponents();
        openApi.setComponents(components);
        apiActionRegistry.definitions().forEach((domain, actions) ->
                actions.forEach((action, definition) -> addPath(paths, components, domain, action, definition)));
        openApi.setPaths(paths);
    }

    /**
     * 注册单个动作的文档路径
     *
     * @param paths      文档路径集合
     * @param components 文档模型集合
     * @param domain     业务域
     * @param action     动作编码
     * @param definition 动作定义
     */
    private void addPath(Paths paths, Components components, String domain,
                         String action, ActionDefinition definition) {
        String entryPath = definition.open()
                ? ActionConstant.OPEN_ACTION_PATH : ActionConstant.ACTION_PATH;
        String docPath = entryPath + "/" + action;
        if (Objects.nonNull(paths.get(docPath))) {
            docPath = entryPath + "/" + domain + "." + action;
        }
        Operation operation = buildOperation(components, entryPath, action, definition);
        paths.addPathItem(docPath, new PathItem().post(operation));
    }

    /**
     * 组装单个动作的接口说明
     *
     * @param components 文档模型集合
     * @param entryPath  实际动作入口
     * @param action     动作编码
     * @param definition 动作定义
     * @return 接口说明
     */
    private Operation buildOperation(Components components, String entryPath,
                                     String action, ActionDefinition definition) {
        Method method = AopUtils.getMostSpecificMethod(definition.method(),
                AopUtils.getTargetClass(definition.target()));
        io.swagger.v3.oas.annotations.Operation annotation =
                AnnotatedElementUtils.findMergedAnnotation(method, io.swagger.v3.oas.annotations.Operation.class);
        Operation operation = new Operation();
        operation.setOperationId(action.replaceAll("[^A-Za-z0-9_]", "_"));
        operation.setSummary(summary(annotation, action));
        operation.setDescription(description(annotation, entryPath, action, definition.open()));
        operation.addTagsItem(tagOf(definition));
        operation.addExtension("x-action", action);
        operation.addExtension("x-actual-path", entryPath);
        applyParameters(operation, definition.parameters());
        applyRequestBody(operation, components, action, definition.parameters());
        applyResponses(operation, annotation, method);
        return operation;
    }

    /**
     * 取动作摘要，未声明时回退为动作编码
     *
     * @param annotation 方法上的 @Operation
     * @param action     动作编码
     * @return 摘要
     */
    private String summary(io.swagger.v3.oas.annotations.Operation annotation, String action) {
        return Objects.isNull(annotation) || StringUtils.isNullOrEmpty(annotation.summary())
                ? action : annotation.summary();
    }

    /**
     * 拼接动作说明，始终携带实际调用入口，避免文档路径被误当成真实路径
     *
     * @param annotation 方法上的 @Operation
     * @param entryPath  实际动作入口
     * @param action     动作编码
     * @param open       是否为开放动作
     * @return 动作说明
     */
    private String description(io.swagger.v3.oas.annotations.Operation annotation,
                               String entryPath, String action, boolean open) {
        String tip = open
                ? "文档路径仅用于区分动作，实际调用入口为 " + entryPath + "，action 参数为 " + action
                : "文档路径仅用于区分动作，实际调用入口为 POST " + entryPath + "，请求体 action 字段为 " + action;
        String original = Objects.isNull(annotation) ? null : annotation.description();
        return StringUtils.isNullOrEmpty(original) ? tip : original + "；" + tip;
    }

    /**
     * 取动作提供器的分组名
     *
     * @param definition 动作定义
     * @return 分组名
     */
    private String tagOf(ActionDefinition definition) {
        Class<?> targetClass = AopUtils.getTargetClass(definition.target());
        Tag tag = AnnotatedElementUtils.findMergedAnnotation(targetClass, Tag.class);
        return Objects.isNull(tag) || StringUtils.isNullOrEmpty(tag.name()) ? DEFAULT_TAG : tag.name();
    }

    /**
     * 补齐查询、路径与请求头参数说明
     *
     * @param operation  接口说明
     * @param parameters 动作参数定义
     */
    private void applyParameters(Operation operation, List<ActionParameter> parameters) {
        parameters.stream()
                .filter(item -> item.source() == ActionParameter.Source.QUERY
                        || item.source() == ActionParameter.Source.PATH
                        || item.source() == ActionParameter.Source.HEADER)
                .map(this::toParameter)
                .forEach(operation::addParametersItem);
    }

    /**
     * 将动作参数转换为文档参数
     *
     * @param actionParameter 动作参数定义
     * @return 文档参数
     */
    private Parameter toParameter(ActionParameter actionParameter) {
        Parameter parameter = new Parameter();
        parameter.setName(actionParameter.name());
        parameter.setIn(locationOf(actionParameter.source()));
        parameter.setRequired(actionParameter.required());
        parameter.setSchema(schemaOf(actionParameter.parameter().getType()));
        if (Objects.nonNull(actionParameter.defaultValue())) {
            parameter.setDescription("默认值：" + actionParameter.defaultValue());
        }
        return parameter;
    }

    /**
     * 参数来源到 OpenAPI 参数位置的映射
     *
     * @param source 参数来源
     * @return OpenAPI 参数位置
     */
    private String locationOf(ActionParameter.Source source) {
        return switch (source) {
            case PATH -> "path";
            case HEADER -> "header";
            default -> "query";
        };
    }

    /**
     * 补齐请求体说明，JSON 动作使用 action + payload 结构，文件动作使用 multipart 结构
     *
     * @param operation  接口说明
     * @param components 文档模型集合
     * @param action     动作编码
     * @param parameters 动作参数定义
     */
    private void applyRequestBody(Operation operation, Components components, String action,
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
        schema.addProperty(ACTION_FIELD, actionSchema);
        if (bodyParameters.size() == 1) {
            schema.addProperty(ActionConstant.PAYLOAD_PARAM, bodySchema(components, bodyParameters.getFirst()));
        } else {
            ObjectSchema payload = new ObjectSchema();
            bodyParameters.forEach(item -> payload.addProperty(item.name(), bodySchema(components, item)));
            schema.addProperty(ActionConstant.PAYLOAD_PARAM, payload);
        }
        schema.setRequired(List.of(ACTION_FIELD, ActionConstant.PAYLOAD_PARAM));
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
    private void addSchema(Components components, String name, Schema<?> schema) {
        Map<String, Schema> schemas = components.getSchemas();
        if (Objects.isNull(schemas) || !schemas.containsKey(name)) {
            components.addSchemas(name, schema);
        }
    }

    /**
     * 补齐响应说明，优先使用方法上的 @ApiResponse/@ApiResponses
     *
     * @param operation  接口说明
     * @param annotation 方法上的 @Operation
     * @param method     动作方法
     */
    private void applyResponses(Operation operation, io.swagger.v3.oas.annotations.Operation annotation,
                                Method method) {
        ApiResponses responses = new ApiResponses();
        List<ApiResponse> declared = declaredResponses(annotation, method);
        if (declared.isEmpty()) {
            responses.addApiResponse("200", response("操作成功"));
        } else {
            declared.forEach(item -> responses.addApiResponse(item.responseCode(), response(item.description())));
        }
        operation.setResponses(responses);
    }

    /**
     * 收集动作方法声明的响应，@Operation 内联与独立注解都兼容
     *
     * @param annotation 方法上的 @Operation
     * @param method     动作方法
     * @return 响应声明
     */
    private List<ApiResponse> declaredResponses(io.swagger.v3.oas.annotations.Operation annotation, Method method) {
        List<ApiResponse> declared = new ArrayList<>();
        if (Objects.nonNull(annotation)) {
            declared.addAll(List.of(annotation.responses()));
        }
        io.swagger.v3.oas.annotations.responses.ApiResponses container =
                AnnotatedElementUtils.findMergedAnnotation(method,
                        io.swagger.v3.oas.annotations.responses.ApiResponses.class);
        if (Objects.nonNull(container)) {
            declared.addAll(List.of(container.value()));
        } else {
            ApiResponse single = AnnotatedElementUtils.findMergedAnnotation(method, ApiResponse.class);
            if (Objects.nonNull(single)) {
                declared.add(single);
            }
        }
        return declared;
    }

    /**
     * 构造文档响应
     *
     * @param description 响应说明
     * @return 文档响应
     */
    private io.swagger.v3.oas.models.responses.ApiResponse response(String description) {
        io.swagger.v3.oas.models.responses.ApiResponse response =
                new io.swagger.v3.oas.models.responses.ApiResponse();
        response.setDescription(description);
        return response;
    }

    /**
     * 简单类型到文档模型的映射，其余类型按字符串描述
     *
     * @param type 参数类型
     * @return 文档模型
     */
    private Schema<?> schemaOf(Class<?> type) {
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
