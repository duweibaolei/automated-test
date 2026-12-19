package com.dwl.service.code_analysis.application.handler.changeanalysis.impactgraph;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.code_analysis.mapper.AffectedScopeMapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.service.code_analysis.application.assembler.impactgraph.ImpactGraphAssembler;
import com.dwl.service.code_analysis.application.query.impactgraph.ImpactGraphQuery;
import com.dwl.service.code_analysis.application.vo.impactgraph.ImpactGraphVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 影响关系图查询处理器
 * <p>
 * CQRS 读操作处理器，读取分析落库的变更文件与影响范围后组装图数据
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        影响关系图查询处理器
        
        CQRS 读操作处理器，读取分析落库的变更文件与影响范围后组装图数据
        """)
public class ImpactGraphQueryHandler {

    private final ChangeAnalysisMapper changeAnalysisMapper;
    private final AffectedScopeMapper affectedScopeMapper;

    /**
     * 处理影响关系图查询
     *
     * @param query 影响关系图查询
     * @return 影响关系图
     */
    public ImpactGraphVO handle(ImpactGraphQuery query) {
        ChangeAnalysis analysis = changeAnalysisMapper.selectById(query.getAnalysisId());
        if (Objects.isNull(analysis)) {
            throw new BusinessException(ErrorCode.CHANGE_ANALYSIS_NOT_FOUND);
        }
        List<AffectedScope> scopes = affectedScopeMapper.selectList(
                new LambdaQueryWrapper<AffectedScope>()
                        .eq(AffectedScope::getAnalysisId, analysis.getId())
                        .orderByAsc(AffectedScope::getId));
        ImpactGraphVO graph = ImpactGraphAssembler.assemble(analysis, scopes);
        log.info("影响关系图已组装：analysisId={}，nodes={}，edges={}，starFallback={}",
                analysis.getId(), graph.getMeta().getNodeCount(), graph.getMeta().getEdgeCount(),
                graph.getMeta().isStarFallback());
        return graph;
    }
}
