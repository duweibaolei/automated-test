package com.dwl.service.code_analysis.application.handler.changeanalysis;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.testmanagement.AffectedType;
import com.dwl.common.enums.testmanagement.HandlingStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.port.AffectedCaseQueryPort;
import com.dwl.model.domain.code_analysis.port.AffectedCaseRecord;
import com.dwl.service.code_analysis.application.assembler.AffectedCaseVoAssembler;
import com.dwl.service.code_analysis.application.query.AffectedCasePageQuery;
import com.dwl.service.code_analysis.application.vo.AffectedCaseVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.ANALYSIS_ID_REQUIRED_MESSAGE;

/**
 * 受影响用例分页查询处理器
 * <p>
 * CQRS 读操作处理器，通过代码分析域的 AffectedCaseQueryPort 读取用例关联读模型，
 * 影响类型与处理状态直接取自关联表，自动化状态由用例来源派生，推荐动作由影响类型
 * 与处理状态派生，不新增表也不修改已有契约
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        受影响用例分页查询处理器
        
        CQRS 读操作处理器，通过代码分析域的 AffectedCaseQueryPort 读取用例关联读模型，影响类型与处理状态直接取自关联表，自动化状态由用例来源派生，推荐动作由影响类型与处理状态派生，不新增表也不修改已有契约
        """)
public class AffectedCasePageQueryHandler {

    private final ChangeAnalysisMapper changeAnalysisMapper;
    private final AffectedCaseQueryPort affectedCaseQueryPort;

    /**
     * 处理受影响用例分页查询
     *
     * @param query 受影响用例分页查询
     * @return 分页结果
     */
    public PageResult<AffectedCaseVO> handle(AffectedCasePageQuery query) {
        validateQuery(query);

        ChangeAnalysis changeAnalysis = changeAnalysisMapper.selectById(query.getAnalysisId());
        if (Objects.isNull(changeAnalysis)) {
            throw new BusinessException(ErrorCode.CHANGE_ANALYSIS_NOT_FOUND);
        }

        List<AffectedCaseRecord> records = affectedCaseQueryPort.findAffectedCases(
                query.getAnalysisId(), query.getAffectedType(), query.getHandlingStatus());
        List<AffectedCaseVO> affectedCases = records.stream()
                .map(AffectedCaseVoAssembler::toAffectedCaseVO)
                .filter(affectedCase -> matchesKeyword(affectedCase, query.getKeyword()))
                .collect(Collectors.toList());

        return PageQueryExecutor.paginate(query, affectedCases);
    }

    /**
     * 校验查询参数
     *
     * @param query 受影响用例分页查询
     */
    private void validateQuery(AffectedCasePageQuery query) {
        if (Objects.isNull(query.getAnalysisId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, ANALYSIS_ID_REQUIRED_MESSAGE);
        }
        if (StringUtils.isNotNull(query.getAffectedType()) && !AffectedType.exists(query.getAffectedType())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "影响类型不合法：" + query.getAffectedType());
        }
        if (StringUtils.isNotNull(query.getHandlingStatus())
                && !HandlingStatus.exists(query.getHandlingStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "处理状态不合法：" + query.getHandlingStatus());
        }
    }

    /**
     * 判断用例是否命中关键字
     *
     * @param affectedCase 受影响用例 VO
     * @param keyword      关键字
     * @return 是否命中
     */
    private boolean matchesKeyword(AffectedCaseVO affectedCase, String keyword) {
        if (!StringUtils.isNotNull(keyword)) {
            return true;
        }
        String normalizedKeyword = keyword.toLowerCase(Locale.ROOT);
        return containsIgnoreCase(affectedCase.get(AffectedCaseRecord::getCaseNo), normalizedKeyword)
                || containsIgnoreCase(affectedCase.get(AffectedCaseRecord::getCaseName), normalizedKeyword);
    }

    /**
     * 忽略大小写判断包含
     *
     * @param value             被检查文本
     * @param normalizedKeyword 已转小写的关键字
     * @return 是否包含
     */
    private boolean containsIgnoreCase(String value, String normalizedKeyword) {
        return Objects.nonNull(value) && value.toLowerCase(Locale.ROOT).contains(normalizedKeyword);
    }
}
