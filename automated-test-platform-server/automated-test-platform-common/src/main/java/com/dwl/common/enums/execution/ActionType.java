package com.dwl.common.enums.execution;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 动作类型枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "动作类型枚举")
public enum ActionType implements CodedEnum {

    // 导航类动作
    /**
     * 页面导航
     */
    NAVIGATE("navigate", "页面导航"),
    /**
     * 页面刷新
     */
    RELOAD("reload", "页面刷新"),
    /**
     * 浏览器后退
     */
    GO_BACK("goBack", "浏览器后退"),
    /**
     * 浏览器前进
     */
    GO_FORWARD("goForward", "浏览器前进"),
    // 元素交互动作
    /**
     * 点击
     */
    CLICK("click", "点击"),
    /**
     * 双击
     */
    DOUBLE_CLICK("dblClick", "双击"),
    /**
     * 右键
     */
    RIGHT_CLICK("rightClick", "右键"),
    // 输入动作
    /**
     * 输入文本
     */
    TYPE("type", "输入文本"),
    /**
     * 清空输入
     */
    CLEAR("clear", "清空输入"),
    /**
     * 选择选项
     */
    SELECT_OPTION("selectOption", "选择选项"),
    /**
     * 勾选
     */
    CHECK("check", "勾选"),
    /**
     * 取消勾选
     */
    UNCHECK("uncheck", "取消勾选"),
    // 键盘动作
    /**
     * 按键
     */
    PRESS_KEY("pressKey", "按键"),
    /**
     * 快捷键
     */
    HOTKEY("hotkey", "快捷键"),
    // 拖拽动作
    /**
     * 拖拽
     */
    DRAG_AND_DROP("dragAndDrop", "拖拽"),
    // 窗口/标签页动作
    /**
     * 切换标签页
     */
    SWITCH_TAB("switchTab", "切换标签页"),
    /**
     * 关闭标签页
     */
    CLOSE_TAB("closeTab", "关闭标签页"),
    /**
     * 切换框架
     */
    SWITCH_FRAME("switchFrame", "切换框架"),
    // 等待动作
    /**
     * 等待
     */
    WAIT_FOR("waitFor", "等待"),
    /**
     * 等待元素
     */
    WAIT_FOR_ELEMENT("waitForElement", "等待元素"),
    /**
     * 断言
     */
    ASSERT("assert", "断言"),
    // 文件操作
    /**
     * 上传文件
     */
    UPLOAD_FILE("uploadFile", "上传文件"),
    /**
     * 下载文件
     */
    DOWNLOAD_FILE("downloadFile", "下载文件"),
    // 其他动作
    /**
     * 悬停
     */
    HOVER("hover", "悬停"),
    /**
     * 滚动
     */
    SCROLL("scroll", "滚动"),
    /**
     * 执行脚本
     */
    EXECUTE_SCRIPT("executeScript", "执行脚本"),
    // 认证动作
    /**
     * 登录获取令牌
     */
    LOGIN("login", "登录获取令牌");
    /**
     * 动作编码
     */
    private final String code;

    /**
     * 中文描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return ActionType 枚举，若未找到则为 null
     */
    public static ActionType fromCode(String code) {
        return CodedEnum.fromCode(ActionType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ActionType.class, code);
    }

}