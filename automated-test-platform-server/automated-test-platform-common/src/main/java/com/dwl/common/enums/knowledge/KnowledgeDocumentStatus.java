package com.dwl.common.enums.knowledge;

import com.dwl.common.enums.base.ValuedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 知识文档处理状态
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "知识文档处理状态")
public enum KnowledgeDocumentStatus implements ValuedEnum {

    /**
     * 待处理
     */
    PENDING(0, "待处理"),

    /**
     * 处理中
     */
    PROCESSING(1, "处理中"),

    /**
     * 已就绪
     */
    READY(2, "已就绪"),

    /**
     * 失败
     */
    FAILED(3, "失败");

    /**
     * 状态值
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String description;

    /**
     * 根据状态值获取枚举
     *
     * @param value 状态值
     * @return 知识文档处理状态，未找到时返回 null
     */
    public static KnowledgeDocumentStatus of(Integer value) {
        return ValuedEnum.of(KnowledgeDocumentStatus.class, value);
    }
}
