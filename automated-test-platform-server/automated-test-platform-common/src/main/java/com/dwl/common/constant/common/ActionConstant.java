package com.dwl.common.constant.common;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 接口动作常量
 * <p>
 * 统一维护动作入口、请求参数、通用操作名与关联对象类型，接口动作契约保持不变。
 *
 * @Author ByDWL
 */
@Schema(description = """
        接口动作常量
        
        统一维护动作入口、请求参数、通用操作名与关联对象类型，接口动作契约保持不变。
        """)
public final class ActionConstant {

    /**
     * 统一动作业务域编码
     */
    public static final String API_DOMAIN = "atp";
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
     * 列表查询操作
     */
    public static final String LIST = "list";
    /**
     * 新增操作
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
     * 分页查询目标
     */
    public static final String PAGE = "page";
    /**
     * 详情查询目标
     */
    public static final String DETAIL = "detail";
    /**
     * 树形查询目标
     */
    public static final String TREE = "tree";
    /**
     * 重置密码操作
     */
    public static final String RESET_PASSWORD = "reset_password";
    /**
     * 新增字典数据操作
     */
    public static final String ADD_DATA = "add_data";
    /**
     * 删除字典数据操作
     */
    public static final String DELETE_DATA = "delete_data";
    /**
     * 同步分支操作
     */
    public static final String SYNC_BRANCHES = "sync_branches";
    /**
     * 步骤排序操作
     */
    public static final String REORDER = "reorder";
    /**
     * 状态流转操作
     */
    public static final String TRANSITION = "transition";
    /**
     * 启停切换操作
     */
    public static final String TOGGLE_ENABLED = "toggleEnabled";
    /**
     * 启用操作
     */
    public static final String ENABLE = "enable";
    /**
     * 停用操作
     */
    public static final String DISABLE = "disable";
    /**
     * 取消操作
     */
    public static final String CANCEL = "cancel";
    /**
     * 暂停操作
     */
    public static final String PAUSE = "pause";
    /**
     * 恢复操作
     */
    public static final String RESUME = "resume";
    /**
     * 批量绑定操作
     */
    public static final String BATCH_BIND = "batch_bind";
    /**
     * 绑定操作
     */
    public static final String BIND = "bind";
    /**
     * 解绑操作
     */
    public static final String UNBIND = "unbind";
    /**
     * 清空关联操作
     */
    public static final String CLEAR = "clear";
    /**
     * 标签关联对象
     */
    public static final String TARGET_TAG = "tag";
    /**
     * 业务链路关联对象
     */
    public static final String TARGET_LINK = "link";
    /**
     * 数据集关联对象
     */
    public static final String TARGET_DATA_SET = "dataSet";
    /**
     * 资源 ID 必填提示
     */
    public static final String RESOURCE_ID_REQUIRED_MESSAGE = "资源 ID 不能为空";

    private ActionConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
