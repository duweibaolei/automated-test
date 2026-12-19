package com.dwl.service.test_management.application.command.testcase.version;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用例版本回滚命令
 * <p>
 * 按目标版本快照重建用例基础字段与步骤，并追加一条新版本；可选携带读取时的版本号做乐观锁前置校验
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        用例版本回滚命令
        
        按目标版本快照重建用例基础字段与步骤，并追加一条新版本；可选携带读取时的版本号做乐观锁前置校验
        """)
public class RollbackCaseVersionCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID",
            example = "1")
    @NotNull(message = "用例 ID 不能为空")
    private Long caseId;

    /**
     * 目标版本号
     */
    @Schema(description = "目标版本号",
            example = "3")
    @NotNull(message = "目标版本号不能为空")
    private Integer version;

    /**
     * 读取时的当前版本号，可选
     */
    @Schema(description = "读取时的当前版本号，可选",
            example = "5")
    private Integer expectedVersion;
}
