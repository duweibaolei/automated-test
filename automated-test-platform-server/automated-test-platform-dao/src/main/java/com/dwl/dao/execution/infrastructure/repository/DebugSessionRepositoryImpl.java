package com.dwl.dao.execution.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.execution.DebugSessionStatus;
import com.dwl.dao.execution.mapper.debug.DebugSessionMapper;
import com.dwl.model.domain.execution.aggregate.DebugSession;
import com.dwl.model.domain.execution.repository.DebugSessionRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 单步调试会话仓储实现
 * <p>
 * 基础设施层，实现领域层的 DebugSessionRepository 接口。
 *
 * @Author ByDWL
 */
@Schema(description = """
        单步调试会话仓储实现
        
        基础设施层，实现领域层的 DebugSessionRepository 接口。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class DebugSessionRepositoryImpl implements DebugSessionRepository {

    private final DebugSessionMapper debugSessionMapper;

    /**
     * 根据 ID 查找调试会话
     *
     * @param id 会话 ID
     * @return 会话聚合根，未找到返回 null
     */
    @Override
    public DebugSession findById(Long id) {
        return debugSessionMapper.selectById(id);
    }

    /**
     * 保存调试会话（新增或更新）
     *
     * @param debugSession 会话聚合根
     * @return 保存后的会话
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public DebugSession save(DebugSession debugSession) {
        debugSessionMapper.insertOrUpdate(debugSession);
        return debugSession;
    }

    /**
     * 根据 ID 删除调试会话
     *
     * @param id 会话 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        debugSessionMapper.deleteById(id);
    }

    /**
     * 判断调试会话是否存在
     *
     * @param id 会话 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return debugSessionMapper.exists(
                new LambdaQueryWrapper<DebugSession>().eq(DebugSession::getId, id));
    }

    /**
     * 查询所有非终态会话
     *
     * @return 非终态会话列表
     */
    @Override
    public List<DebugSession> findNonTerminal() {
        return debugSessionMapper.selectList(new LambdaQueryWrapper<DebugSession>()
                .notIn(DebugSession::getStatus,
                        DebugSessionStatus.COMPLETED.getCode(),
                        DebugSessionStatus.STOPPED.getCode(),
                        DebugSessionStatus.FAILED.getCode(),
                        DebugSessionStatus.EXPIRED.getCode())
                .orderByAsc(DebugSession::getId));
    }
}
