package com.dwl.grpc.client.engine;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 引擎分支枚举结果
 * <p>
 * 传输无关的分支枚举结果，分支顺序由引擎保证默认分支置首
 *
 * @param branches 分支列表
 * @Author ByDWL
 */
@Schema(description = """
        引擎分支枚举结果
        
        传输无关的分支枚举结果，分支顺序由引擎保证默认分支置首
        """)
public record EngineBranchList(
        List<EngineBranch> branches
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
