package com.dwl.service.test_management.application.handler.tag;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.test_management.infrastructure.dto.CaseTagCountRow;
import com.dwl.dao.test_management.mapper.tag.CaseTagMapper;
import com.dwl.dao.test_management.mapper.tag.CaseTagRelationMapper;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import com.dwl.service.test_management.application.assembler.CaseTagVoAssembler;
import com.dwl.service.test_management.application.vo.tag.CaseTagVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用例标签列表查询处理器
 * <p>
 * CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        用例标签列表查询处理器
        
        CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型
        """)
public class CaseTagListQueryHandler {

    private final CaseTagMapper caseTagMapper;
    private final CaseTagRelationMapper caseTagRelationMapper;

    /**
     * 处理用例标签列表查询
     *
     * @return 用例标签列表
     */
    public List<CaseTagVO> handle() {
        List<CaseTag> tags = caseTagMapper.selectList(
                new LambdaQueryWrapper<CaseTag>().orderByDesc(CaseTag::getCreatedAt));
        Map<Long, Long> counts = countCases();
        return tags.stream()
                .map(tag -> CaseTagVoAssembler.toVO(tag, counts.getOrDefault(tag.getId(), 0L).intValue()))
                .toList();
    }

    /**
     * 统计所有标签的绑定用例数
     *
     * @return 标签 ID 到未删除关联行数的映射
     */
    private Map<Long, Long> countCases() {
        return caseTagRelationMapper.selectCaseCounts().stream()
                .collect(Collectors.toMap(CaseTagCountRow::getTagId, CaseTagCountRow::getCaseCount));
    }
}
