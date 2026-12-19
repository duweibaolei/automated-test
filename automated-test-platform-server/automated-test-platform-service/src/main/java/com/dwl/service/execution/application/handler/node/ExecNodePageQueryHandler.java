package com.dwl.service.execution.application.handler.node;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.execution.mapper.node.ExecNodeMapper;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.service.execution.application.assembler.ExecutionVoAssembler;
import com.dwl.service.execution.application.query.ExecNodePageQuery;
import com.dwl.service.execution.application.vo.node.ExecNodeVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 执行节点分页查询处理器
 * <p>
 * CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        执行节点分页查询处理器
        
        CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型
        """)
public class ExecNodePageQueryHandler {

    private final ExecNodeMapper execNodeMapper;

    /**
     * 处理执行节点分页查询
     *
     * @param query 执行节点分页查询
     * @return 分页结果
     */
    public PageResult<ExecNodeVO> handle(ExecNodePageQuery query) {
        LambdaQueryWrapper<ExecNode> wrapper = new LambdaQueryWrapper<ExecNode>()
                .eq(StringUtils.isNotNull(query.getStatus()), ExecNode::getStatus, query.getStatus())
                .orderByDesc(ExecNode::getCreatedAt);

        return PageQueryExecutor.execute(execNodeMapper, query, wrapper, ExecutionVoAssembler::toVO);
    }
}
