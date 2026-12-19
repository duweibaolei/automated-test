package com.dwl.service.test_management.application.vo.testcase.version;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.test_management.entity.CaseVersion;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 用例版本视图对象
 * <p>
 * 版本列表不返回快照正文，只返回展示所需的元信息；isCurrent 标记该版本是否为当前版本
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = CaseVersion.class, includeSuperclass = false, exclude = "snapshotJson")
@Schema(description = """
        用例版本视图对象
        
        版本列表不返回快照正文，只返回展示所需的元信息；isCurrent 标记该版本是否为当前版本
        """)
public class CaseVersionVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 版本 ID
     */
    @Schema(description = "版本 ID",
            example = "1")
    private Long id;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 是否为当前版本
     */
    @Schema(description = "是否为当前版本")
    private Boolean isCurrent;
}
