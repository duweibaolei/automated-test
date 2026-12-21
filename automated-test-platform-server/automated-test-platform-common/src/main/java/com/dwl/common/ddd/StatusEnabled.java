package com.dwl.common.ddd;

import com.dwl.common.enums.EnableStatus;

/**
 * 启停状态能力接口
 * <p>
 * 为领域对象提供启用、禁用、状态切换的统一行为，
 * 实现方只需提供 getStatus/setStatus（Lombok @Data 可自动满足契约）。
 *
 * @Author ByDWL
 */
public interface StatusEnabled {

    /**
     * 状态数值编码：1-启用、0-禁用
     *
     * @return 状态数值编码
     */
    Integer getStatus();

    /**
     * 设置启停状态
     *
     * @param status 状态数值编码
     */
    void setStatus(Integer status);

    /**
     * 启用领域对象
     */
    default void enable() {
        setStatus(EnableStatus.ENABLED.getValue());
    }

    /**
     * 禁用领域对象
     */
    default void disable() {
        setStatus(EnableStatus.DISABLED.getValue());
    }

    /**
     * 切换启停状态，状态为空时不做任何处理
     *
     * @param status 目标状态，为空则不处理
     * @throws IllegalArgumentException 当状态值不是 0 或 1 时抛出
     */
    default void changeStatus(Integer status) {
        EnableStatus.apply(status, this::enable, this::disable);
    }

    /**
     * 判断当前是否为启用状态
     *
     * @return 启用则为真
     */
    default boolean isEnabled() {
        return EnableStatus.isEnabled(getStatus());
    }
}