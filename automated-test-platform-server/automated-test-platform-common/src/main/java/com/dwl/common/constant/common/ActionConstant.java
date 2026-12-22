package com.dwl.common.constant.common;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 接口动作常量
 * <p>
 * 统一维护动作入口路径、请求参数名、注解值与 HTTP 契约常量。操作名已迁移至
 * {@link com.dwl.common.enums.action.ActionOperation}，关联对象类型已迁移至
 * {@link com.dwl.common.enums.action.ActionTargetType}。
 *
 * @Author ByDWL
 */
public final class ActionConstant {

    /**
     * 统一动作业务域编码
     */
    public static final String API_DOMAIN = "atp";
    /**
     * 系统管理模块编码
     */
    public static final String MODULE_SYSTEM = "system";
    /**
     * 代码分析模块编码
     */
    public static final String MODULE_CODE_ANALYSIS = "code_analysis";
    /**
     * 测试管理模块编码
     */
    public static final String MODULE_TEST_MANAGEMENT = "test_management";
    /**
     * 执行管控模块编码
     */
    public static final String MODULE_EXECUTION = "execution";
    /**
     * 质量报表模块编码
     */
    public static final String MODULE_QUALITY = "quality";
    /**
     * 智能体模块编码
     */
    public static final String MODULE_AGENT = "agent";
    /**
     * 知识库模块编码
     */
    public static final String MODULE_KNOWLEDGE = "knowledge";
    /**
     * 跨业务域通用动作模块编码
     */
    public static final String MODULE_COMMON = "common";
    /**
     * 普通业务动作入口路径
     */
    public static final String ACTION_PATH = "/api/atp/actions";
    /**
     * 开放动作入口路径
     */
    public static final String OPEN_ACTION_PATH = "/api/open-actions";
    /**
     * 动作名称请求参数
     */
    public static final String ACTION_PARAM = "action";
    /**
     * 动作载荷请求参数
     */
    public static final String PAYLOAD_PARAM = "payload";
    /**
     * 产物存储键请求参数
     */
    public static final String STORAGE_KEY_PARAM = "storageKey";
    /**
     * 上传执行产物动作
     */
    public static final String ARTIFACT_UPLOAD = "executionArtifact.upload";
    /**
     * 下载执行产物动作
     */
    public static final String ARTIFACT_DOWNLOAD = "executionArtifact.download";
    /**
     * 执行产物下载地址默认前缀
     */
    public static final String ARTIFACT_DOWNLOAD_URL = OPEN_ACTION_PATH + "?" + ACTION_PARAM + "="
            + ARTIFACT_DOWNLOAD + "&" + STORAGE_KEY_PARAM + "=";
    /**
     * 创建操作
     */
    public static final String CREATE = "create";
    /**
     * 更新操作
     */
    public static final String UPDATE = "update";
    /**
     * 删除操作
     */
    public static final String DELETE = "delete";
    /**
     * 状态流转操作
     */
    public static final String TRANSITION = "transition";
    /**
     * 启停切换操作
     */
    public static final String TOGGLE_ENABLED = "toggleEnabled";
    /**
     * 资源 ID 必填提示
     */
    public static final String RESOURCE_ID_REQUIRED_MESSAGE = "资源 ID 不能为空";
    /**
     * 动作提供器未声明 @Tag 时 OpenAPI 文档使用的分组名
     */
    public static final String DEFAULT_OPENAPI_TAG = "统一接口动作";

    private ActionConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
