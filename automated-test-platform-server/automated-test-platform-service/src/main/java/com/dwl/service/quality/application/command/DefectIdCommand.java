package com.dwl.service.quality.application.command;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 缺陷 ID 命令
 * <p>
 * 仅携带缺陷 ID 的状态流转命令，供解决、关闭、重开与删除复用；解决人取自当前登录用户
 *
 * @Author ByDWL
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        缺陷 ID 命令
        
        仅携带缺陷 ID 的状态流转命令，供解决、关闭、重开与删除复用；解决人取自当前登录用户
        """)
public class DefectIdCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 缺陷 ID
     */
    @Schema(description = "缺陷 ID")
    private Long defectId;
}
