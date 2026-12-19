package com.dwl.common.enums.code_analysis;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * 文件变更类型枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "文件变更类型枚举")
public enum FileChangeType implements CodedEnum {

    /**
     * 新增
     */
    ADDED("added"),

    /**
     * 修改
     */
    MODIFIED("modified"),

    /**
     * 删除
     */
    DELETED("deleted"),

    /**
     * 重命名
     */
    RENAMED("renamed"),

    /**
     * 未知
     */
    UNKNOWN("unknown");

    /**
     * 编码
     */
    private final String code;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return FileChangeType 枚举，若未找到则为 null
     */
    public static FileChangeType fromCode(String code) {
        return CodedEnum.fromCode(FileChangeType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(FileChangeType.class, code);
    }

    /**
     * 归一化引擎返回的变更类型
     *
     * @param code 原始编码
     * @return 归一化后的编码
     */
    public static String normalize(String code) {
        if (Objects.isNull(code) || code.isBlank()) {
            return UNKNOWN.code;
        }
        String normalized = code.trim().toLowerCase();
        for (FileChangeType type : values()) {
            if (type.code.equals(normalized)) {
                return type.code;
            }
        }
        return UNKNOWN.code;
    }

}
