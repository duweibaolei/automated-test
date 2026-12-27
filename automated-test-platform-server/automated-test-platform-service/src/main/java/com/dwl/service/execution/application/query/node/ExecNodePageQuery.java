package com.dwl.service.execution.application.query.node;

import com.dwl.common.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 执行节点分页查询
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "执行节点分页查询")
public class ExecNodePageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 节点状态：healthy/offline/busy
     */
    @Schema(description = "节点状态：healthy/offline/busy")
    private String status;
}
