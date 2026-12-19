package com.dwl.service.test_management.application.handler.testcase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.dao.test_management.mapper.testcase.version.CaseVersionMapper;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseVersion;
import com.dwl.service.test_management.application.assembler.TestCaseVoAssembler;
import com.dwl.service.test_management.application.query.CaseVersionListQuery;
import com.dwl.service.test_management.application.vo.testcase.version.CaseVersionVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 用例版本列表查询处理器
 * <p>
 * CQRS 读操作，按版本号倒序返回历史版本，并用用例当前版本标记 isCurrent
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        用例版本列表查询处理器
        
        CQRS 读操作，按版本号倒序返回历史版本，并用用例当前版本标记 isCurrent
        """)
public class CaseVersionListQueryHandler {

    private final TestCaseMapper testCaseMapper;
    private final CaseVersionMapper caseVersionMapper;

    /**
     * 处理用例版本列表查询
     *
     * @param query 用例版本列表查询
     * @return 版本视图对象列表
     */
    public List<CaseVersionVO> handle(CaseVersionListQuery query) {
        TestCase testCase = testCaseMapper.selectById(query.getCaseId());
        if (Objects.isNull(testCase)) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }
        List<CaseVersion> versions = caseVersionMapper.selectList(
                new LambdaQueryWrapper<CaseVersion>()
                        .eq(CaseVersion::getCaseId, query.getCaseId())
                        .orderByDesc(CaseVersion::getVersion));
        return TestCaseVoAssembler.toVersionVOs(versions, testCase.getVersion());
    }
}
