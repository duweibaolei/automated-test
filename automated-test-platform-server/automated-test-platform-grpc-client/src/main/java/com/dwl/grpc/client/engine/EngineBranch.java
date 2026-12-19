package com.dwl.grpc.client.engine;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 引擎分支信息
 * <p>
 * 传输无关的分支条目，不暴露 protobuf 生成类型
 *
 * @param name          分支名
 * @param defaultBranch 是否为默认分支
 * @Author ByDWL
 */
@Schema(description = """
        引擎分支信息
        
        传输无关的分支条目，不暴露 protobuf 生成类型
        """)
public record EngineBranch(
        String name,
        boolean defaultBranch
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
