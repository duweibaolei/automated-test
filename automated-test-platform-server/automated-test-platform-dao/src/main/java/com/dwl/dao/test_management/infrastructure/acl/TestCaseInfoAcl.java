package com.dwl.dao.test_management.infrastructure.acl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.model.domain.execution.port.testcase.TestCaseInfo;
import com.dwl.model.domain.execution.port.testcase.TestCaseInfoPort;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * 用例信息 ACL
 * <p>
 * 实现执行管控域定义的 TestCaseInfoPort，在测试管理域内读取用例，只对外暴露执行域的读模型。
 *
 * @Author ByDWL
 */
@Schema(description = """
        用例信息 ACL
        
        实现执行管控域定义的 TestCaseInfoPort，在测试管理域内读取用例，只对外暴露执行域的读模型。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class TestCaseInfoAcl implements TestCaseInfoPort {

    private final TestCaseMapper testCaseMapper;

    /**
     * 按 ID 批量查询用例信息
     *
     * @param caseIds 用例 ID 集合
     * @return 已存在的用例信息
     */
    @Override
    public List<TestCaseInfo> findByIds(Collection<Long> caseIds) {
        if (Objects.isNull(caseIds) || caseIds.isEmpty()) {
            return List.of();
        }
        return testCaseMapper.selectList(new LambdaQueryWrapper<TestCase>()
                        .in(TestCase::getId, caseIds))
                .stream()
                .filter(Objects::nonNull)
                .map(testCase -> new TestCaseInfo(testCase.getId(), testCase.getCaseNo(),
                        testCase.getCaseName(), testCase.getStatus(), testCase.getSource()))
                .toList();
    }
}
