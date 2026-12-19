package com.dwl.model.domain.execution.repository;

import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.execution.aggregate.DebugSession;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 单步调试会话仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层；只操作 DebugSession 聚合根
 *
 * @Author ByDWL
 */
@Schema(description = """
        单步调试会话仓储接口
        
        定义在领域层，实现在基础设施层；只操作 DebugSession 聚合根
        """)
public interface DebugSessionRepository extends Repository<DebugSession, Long> {

    /**
     * 查询所有非终态会话
     * <p>
     * 供超时看门狗批量判定使用，终态会话不再参与判定
     *
     * @return 非终态会话列表
     */
    List<DebugSession> findNonTerminal();
}
