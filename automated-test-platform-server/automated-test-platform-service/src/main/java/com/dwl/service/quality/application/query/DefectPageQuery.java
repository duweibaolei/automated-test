package com.dwl.service.quality.application.query;

import com.dwl.common.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 缺陷分页查询
 * <p>
 * 支持按报告、状态与严重等级筛选
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = """
        缺陷分页查询
        
        支持按报告、状态与严重等级筛选
        """)
public class DefectPageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 关联报告 ID
     */
    @Schema(description = "关联报告 ID")
    private Long reportId;

    /**
     * 缺陷状态
     */
    @Schema(description = "缺陷状态")
    private String status;

    /**
     * 严重等级
     */
    @Schema(description = "严重等级")
    private String severity;
}
