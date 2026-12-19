package com.dwl.common.enums.testmanagement;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 受影响用例推荐动作枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "受影响用例推荐动作枚举")
public enum RecommendedAction implements CodedEnum {

    /**
     * 无需处理
     */
    NONE("none", "无需处理"),

    /**
     * 新建用例
     */
    CREATE_CASE("create_case", "新建用例"),

    /**
     * 更新用例
     */
    UPDATE_CASE("update_case", "更新用例"),

    /**
     * 归档用例
     */
    ARCHIVE_CASE("archive_case", "归档用例"),

    /**
     * 评审并回归测试
     */
    REVIEW_AND_TEST("review_and_test", "评审并回归测试");

    /**
     * 编码
     */
    private final String code;

    /**
     * 描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return RecommendedAction 枚举，若未找到则为 null
     */
    public static RecommendedAction fromCode(String code) {
        return CodedEnum.fromCode(RecommendedAction.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(RecommendedAction.class, code);
    }

}
