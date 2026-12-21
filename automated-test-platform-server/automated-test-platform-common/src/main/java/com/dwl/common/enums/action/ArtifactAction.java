package com.dwl.common.enums.action;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 执行产物动作枚举
 * <p>
 * 统一维护执行产物上传与下载的开放动作编码及业务含义，枚举直接持有编码值。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        执行产物动作枚举
        
        统一维护执行产物上传与下载的开放动作编码及业务含义，枚举直接持有编码值。
        """)
public enum ArtifactAction implements CodedEnum {

    /**
     * 上传执行产物动作
     */
    UPLOAD("executionArtifact.upload", "上传执行产物"),
    /**
     * 下载执行产物动作
     */
    DOWNLOAD("executionArtifact.download", "下载执行产物");

    /**
     * 动作编码
     */
    @Schema(description = "动作编码")
    private final String code;

    /**
     * 动作描述
     */
    @Schema(description = "动作描述")
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 动作编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static ArtifactAction fromCode(String code) {
        return CodedEnum.fromCode(ArtifactAction.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 动作编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ArtifactAction.class, code);
    }
}
