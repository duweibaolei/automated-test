package com.dwl.common.enums.execution.artifact;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 执行产物类型枚举
 * <p>
 * 统一维护截图与视频等执行产物的分类编码及业务含义。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        执行产物类型枚举
        
        统一维护截图与视频等执行产物的分类编码及业务含义。
        """)
public enum ArtifactKind implements CodedEnum {

    /**
     * 截图
     */
    SCREENSHOT("screenshot", "截图"),
    /**
     * 视频
     */
    VIDEO("video", "视频");

    /**
     * 产物类型编码
     */
    @Schema(description = "产物类型编码")
    private final String code;

    /**
     * 产物类型描述
     */
    @Schema(description = "产物类型描述")
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 产物类型编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static ArtifactKind fromCode(String code) {
        return CodedEnum.fromCode(ArtifactKind.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 产物类型编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ArtifactKind.class, code);
    }
}