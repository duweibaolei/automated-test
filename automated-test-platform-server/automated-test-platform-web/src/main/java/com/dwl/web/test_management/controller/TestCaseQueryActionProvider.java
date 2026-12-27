package com.dwl.web.test_management.controller;

import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.result.PageResult;
import com.dwl.service.test_management.application.query.CaseStepListQuery;
import com.dwl.service.test_management.application.query.CaseVersionListQuery;
import com.dwl.service.test_management.application.query.TestCaseDetailQuery;
import com.dwl.service.test_management.application.query.TestCasePageQuery;
import com.dwl.service.test_management.application.service.testcase.crud.TestCaseQueryService;
import com.dwl.service.test_management.application.service.testcase.step.TestCaseStepService;
import com.dwl.service.test_management.application.service.testcase.version.TestCaseVersionService;
import com.dwl.service.test_management.application.vo.testcase.TestCaseDetailVO;
import com.dwl.service.test_management.application.vo.testcase.TestCaseVO;
import com.dwl.service.test_management.application.vo.testcase.step.CaseStepVO;
import com.dwl.service.test_management.application.vo.testcase.version.CaseVersionVO;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

/**
 * 测试用例查询动作提供器
 * <p>
 * 统一提供用例分页、详情、步骤和版本查询动作。
 *
 * @Author ByDWL
 */
@ApiDomain(resource = "testCase")
@RequiredArgsConstructor
@PreAuthorize(PermissionConstant.HAS_CASE_READ)
@Tag(name = "测试用例查询", description = """
        测试用例查询动作提供器
        
        统一提供用例分页、详情、步骤和版本查询动作。
        """)
public class TestCaseQueryActionProvider implements ApiActionProvider {

    /** 协作依赖：{@link TestCaseQueryService} */
    private final TestCaseQueryService testCaseQueryService;
    /** 协作依赖：{@link TestCaseStepService} */
    private final TestCaseStepService testCaseStepService;
    /** 协作依赖：{@link TestCaseVersionService} */
    private final TestCaseVersionService testCaseVersionService;

    /**
     * 分页查询测试用例
     *
     * @param query 分页查询条件
     * @return 用例分页结果
     */
    @ApiAction("page")
    @Operation(summary = "分页查询测试用例", description = "按模块、优先级等条件分页查询用例；分页参数非法时回退默认值")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "400", description = "查询参数校验失败")
    })
    public PageResult<TestCaseVO> page(TestCasePageQuery query) {
        return testCaseQueryService.page(query);
    }

    /**
     * 查询测试用例详情
     *
     * @param query 用例详情查询
     * @return 用例详情
     */
    @ApiAction("detail")
    @Operation(summary = "查询测试用例详情", description = "按用例 ID 返回用例主体、步骤与关联信息")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "400", description = "查询参数校验失败")
    })
    public TestCaseDetailVO detail(TestCaseDetailQuery query) {
        return testCaseQueryService.getDetail(query);
    }

    /**
     * 查询用例步骤列表
     *
     * @param query 步骤列表查询
     * @return 步骤列表
     */
    @ApiAction("list-steps")
    @Operation(summary = "查询用例步骤列表", description = "按用例 ID 返回按序号排列的步骤列表")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "400", description = "查询参数校验失败")
    })
    public List<CaseStepVO> listSteps(CaseStepListQuery query) {
        return testCaseStepService.listSteps(query);
    }

    /**
     * 查询用例版本列表
     *
     * @param query 版本列表查询
     * @return 版本列表
     */
    @ApiAction("list-versions")
    @Operation(summary = "查询用例版本列表", description = "按用例 ID 返回历史版本列表，按版本号倒序排列")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "400", description = "查询参数校验失败")
    })
    public List<CaseVersionVO> listVersions(CaseVersionListQuery query) {
        return testCaseVersionService.listVersions(query);
    }
}
