package com.dwl.web.system.action;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.Objects;
import java.util.Set;

import static com.dwl.common.constant.common.ActionConstant.RESOURCE_ID_REQUIRED_MESSAGE;

/**
 * 系统管理动作参数转换器
 * <p>
 * 将动作中的 JSON 数据转换为强类型 Query 或 Command，并执行与原 HTTP 请求体一致的校验。
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class SystemActionBinder {

    /** 协作依赖：{@link ObjectMapper} */
    private final ObjectMapper objectMapper;
    /** 协作依赖：{@link Validator} */
    private final Validator validator;

    /**
     * 转换并校验动作数据
     *
     * @param request 动作请求
     * @param type    目标查询或命令类型
     * @param <T>     目标类型
     * @return 转换后的对象
     */
    public <T> T bind(SystemActionRequest request, Class<T> type) {
        return bind(request, type, null);
    }

    /**
     * 将主资源 ID 写入指定命令字段后转换并校验
     *
     * @param request 动作请求
     * @param type    命令类型
     * @param idField 命令中的主资源 ID 字段名
     * @param <T>     命令类型
     * @return 转换后的命令
     */
    public <T> T bindWithId(SystemActionRequest request, Class<T> type, String idField) {
        return bind(request, type, idField);
    }

    /**
     * 转换并校验分页查询，页码和每页条数默认值由分页查询基类统一处理
     *
     * @param request 动作请求
     * @param type    分页查询类型
     * @param <T>     目标类型
     * @return 转换后的查询对象
     */
    public <T> T bindPage(SystemActionRequest request, Class<T> type) {
        return bind(request, type, null);
    }

    /**
     * 转换并校验动作数据
     *
     * @param request 动作请求
     * @param type    目标查询或命令类型
     * @param idField 需要写入主资源 ID 的字段名，为空时不写入
     * @param <T>     目标类型
     * @return 转换后的对象
     */
    private <T> T bind(SystemActionRequest request, Class<T> type, String idField) {
        try {
            ObjectNode data = Objects.isNull(request.data()) || request.data().isNull()
                    ? objectMapper.createObjectNode() : request.data().deepCopy().asObject();
            if (Objects.nonNull(idField)) {
                data.put(idField, requireId(request));
            }
            T value = objectMapper.treeToValue(data, type);
            Set<ConstraintViolation<T>> violations = validator.validate(value);
            if (!violations.isEmpty()) {
                throw new ConstraintViolationException(violations);
            }
            return value;
        } catch (JacksonException | IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "系统管理动作参数格式错误", exception);
        }
    }

    /**
     * 获取必填主资源 ID
     *
     * @param request 动作请求
     * @return 主资源 ID
     */
    public Long requireId(SystemActionRequest request) {
        if (Objects.isNull(request.id())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, RESOURCE_ID_REQUIRED_MESSAGE);
        }
        return request.id();
    }

    /**
     * 获取必填子资源 ID
     *
     * @param request 动作请求
     * @return 子资源 ID
     */
    public Long requireDataId(SystemActionRequest request) {
        if (Objects.isNull(request.dataId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "子资源 ID 不能为空");
        }
        return request.dataId();
    }

    /**
     * 构造不支持操作的业务异常
     *
     * @param resource  资源名称
     * @param operation 操作类型
     * @return 业务异常
     */
    public BusinessException unsupported(String resource, String operation) {
        return new BusinessException(ErrorCode.BAD_REQUEST,
                "不支持的" + resource + "操作：" + operation);
    }
}
