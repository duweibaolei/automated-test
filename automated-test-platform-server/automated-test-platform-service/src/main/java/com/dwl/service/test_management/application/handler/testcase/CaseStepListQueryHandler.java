package com.dwl.service.test_management.application.handler.testcase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.test_management.mapper.testcase.step.CaseStepMapper;
import com.dwl.model.domain.test_management.entity.CaseStep;
import com.dwl.service.test_management.application.assembler.TestCaseVoAssembler;
import com.dwl.service.test_management.application.query.CaseStepListQuery;
import com.dwl.service.test_management.application.vo.testcase.step.CaseStepVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 用例步骤列表查询处理器
 * <p>
 * CQRS 读操作，直接读取步骤表并按步骤顺序返回，不做归属校验之外的聚合加载
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        用例步骤列表查询处理器
        
        CQRS 读操作，直接读取步骤表并按步骤顺序返回，不做归属校验之外的聚合加载
        """)
public class CaseStepListQueryHandler {

    private final CaseStepMapper caseStepMapper;

    /**
     * 处理用例步骤列表查询
     *
     * @param query 用例步骤列表查询
     * @return 步骤视图对象列表
     */
    public List<CaseStepVO> handle(CaseStepListQuery query) {
        List<CaseStep> steps = caseStepMapper.selectList(new LambdaQueryWrapper<CaseStep>()
                .eq(CaseStep::getCaseId, query.getCaseId())
                .orderByAsc(CaseStep::getStepOrder)
                .orderByAsc(CaseStep::getId));
        return TestCaseVoAssembler.toStepVOs(steps);
    }
}
