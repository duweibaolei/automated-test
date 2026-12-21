package com.dwl.model.domain.code_analysis.port;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 受影响用例记录
 * <p>
 * 代码分析域读模型，由测试管理域的用例与分析关联及其用例信息拼装，供查询侧组装 VO
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        受影响用例记录
        
        代码分析域读模型，由测试管理域的用例与分析关联及其用例信息拼装，供查询侧组装 VO
        """)
public class AffectedCaseRecord implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 关联关系 ID
     */
    @Schema(description = "关联关系 ID")
    private Long relationId;

    /**
     * 分析 ID
     */
    @Schema(description = "分析 ID")
    private Long analysisId;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID")
    private Long caseId;

    /**
     * 用例编号
     */
    @Schema(description = "用例编号")
    private String caseNo;

    /**
     * 用例名称
     */
    @Schema(description = "用例名称")
    private String caseName;

    /**
     * 所属模块名称
     */
    @Schema(description = "所属模块名称")
    private String moduleName;

    /**
     * 用例优先级
     */
    @Schema(description = "用例优先级")
    private String priority;

    /**
     * 用例状态
     */
    @Schema(description = "用例状态")
    private String caseStatus;

    /**
     * 用例来源
     */
    @Schema(description = "用例来源")
    private String caseSource;

    /**
     * 自动化状态
     */
    @Schema(description = "自动化状态")
    private String automationStatus;

    /**
     * 受影响类型
     */
    @Schema(description = "受影响类型")
    private String affectedType;

    /**
     * 处理状态
     */
    @Schema(description = "处理状态")
    private String handlingStatus;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}