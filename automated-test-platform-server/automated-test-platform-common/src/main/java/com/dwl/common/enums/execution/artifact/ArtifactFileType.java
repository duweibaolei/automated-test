package com.dwl.common.enums.execution.artifact;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 执行产物文件类型枚举
 * <p>
 * 统一维护产物扩展名、所属产物类型与响应内容类型的映射关系。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        执行产物文件类型枚举
        
        统一维护产物扩展名、所属产物类型与响应内容类型的映射关系。
        """)
public enum ArtifactFileType implements CodedEnum {

    /**
     * PNG 图片
     */
    PNG("png", ArtifactKind.SCREENSHOT, "image/png", "PNG 图片"),
    /**
     * JPG 图片
     */
    JPG("jpg", ArtifactKind.SCREENSHOT, "image/jpeg", "JPEG 图片"),
    /**
     * JPEG 图片
     */
    JPEG("jpeg", ArtifactKind.SCREENSHOT, "image/jpeg", "JPEG 图片"),
    /**
     * WebP 图片
     */
    WEBP("webp", ArtifactKind.SCREENSHOT, "image/webp", "WebP 图片"),
    /**
     * MP4 视频
     */
    MP4("mp4", ArtifactKind.VIDEO, "video/mp4", "MP4 视频"),
    /**
     * WebM 视频
     */
    WEBM("webm", ArtifactKind.VIDEO, "video/webm", "WebM 视频");

    /**
     * 文件扩展名
     */
    @Schema(description = "文件扩展名")
    private final String code;

    /**
     * 所属产物类型
     */
    @Schema(description = "所属产物类型")
    private final ArtifactKind artifactKind;

    /**
     * 响应内容类型
     */
    @Schema(description = "响应内容类型")
    private final String contentType;

    /**
     * 文件类型描述
     */
    @Schema(description = "文件类型描述")
    private final String description;

    /**
     * 根据扩展名获取枚举
     *
     * @param code 文件扩展名
     * @return 匹配的枚举，未找到则为 null
     */
    public static ArtifactFileType fromCode(String code) {
        return CodedEnum.fromCode(ArtifactFileType.class, code);
    }

    /**
     * 检查扩展名是否存在
     *
     * @param code 文件扩展名
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ArtifactFileType.class, code);
    }
}