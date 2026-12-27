package com.dwl.web.test_management.controller;

import com.dwl.common.audit.AuditLog;
import com.dwl.common.audit.AuditTargetId;
import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.service.test_management.application.command.testcase.CreateTestCaseCommand;
import com.dwl.service.test_management.application.command.testcase.DeleteTestCaseCommand;
import com.dwl.service.test_management.application.command.testcase.UpdateTestCaseCommand;
import com.dwl.service.test_management.application.command.testcase.generate.GenerateTestCasesCommand;
import com.dwl.service.test_management.application.command.testcase.merge.MergeGeneratedCaseCommand;
import com.dwl.service.test_management.application.service.testcase.crud.TestCaseCommandService;
import com.dwl.service.test_management.application.service.testcase.generation.TestCaseGenerationService;
import com.dwl.service.test_management.application.vo.testcase.generation.TestCaseGenerationVO;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;

import static com.dwl.common.constant.common.ActionConstant.*;

/**
 * 测试用例写操作动作提供器
 * <p>
 * 统一提供用例生成、合并、创建、更新和删除动作。
 *
 * @Author ByDWL
 */
@ApiDomain(resource = "testCase")
@RequiredArgsConstructor
@PreAuthorize(PermissionConstant.HAS_CASE_WRITE)
@Tag(name = "测试用例写操作", description = """
        测试用例写操作动作提供器
        
        统一提供用例生成、合并、创建、更新和删除动作。
        """)
public class TestCaseCommandActionProvider implements ApiActionProvider {

    /** 协作依赖：{@link TestCaseCommandService} */
    private final TestCaseCommandService testCaseCommandService;
    /** 协作依赖：{@link TestCaseGenerationService} */
    private final TestCaseGenerationService testCaseGenerationService;

    /**
     * AI 生成测试用例
     *
     * @param command 生成命令
     * @return 预览或落库结果
     */
    @ApiAction("generate")
    @Operation(summary = "AI 生成测试用例", description = "按页面与需求描述生成用例草稿；preview 为 true 时仅预览，确认落库时回传草稿与来源")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "生成完成，返回预览或落库结果"),
            @ApiResponse(responseCode = "400", description = "生成参数校验失败")
    })
    public TestCaseGenerationVO generate(GenerateTestCasesCommand command) {
        return testCaseGenerationService.generate(command);
    }

    /**
     * 合并 AI 建议到已有用例
     *
     * @param command 合并命令
     */
    @ApiAction("merge-generated")
    @AuditLog(module = "test_management", action = "case_merge", targetType = "test_case")
    @Operation(summary = "合并 AI 建议到用例", description = "按期望版本号校验乐观锁后将 AI 建议合并进已有用例，步骤列表按传入顺序重新编号")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "合并完成"),
            @ApiResponse(responseCode = "400", description = "合并参数校验失败")
    })
    public void mergeGenerated(@AuditTargetId MergeGeneratedCaseCommand command) {
        testCaseGenerationService.mergeGenerated(command);
    }

    /**
     * 创建测试用例
     *
     * @param command 创建命令
     * @return 新用例 ID，以字符串返回避免雪花 ID 精度丢失
     */
    // 待迁移：注解值因编译期常量限制暂保持 ActionConstant.CREATE
    @ApiAction(CREATE)
    @AuditLog(module = "test_management", action = "case_create", targetType = "test_case")
    @Operation(summary = "创建测试用例", description = "创建用例并返回新用例 ID，以字符串返回避免雪花 ID 精度丢失")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "创建成功"),
            @ApiResponse(responseCode = "400", description = "用例参数校验失败")
    })
    public String create(CreateTestCaseCommand command) {
        return String.valueOf(testCaseCommandService.create(command));
    }

    /**
     * 更新测试用例
     *
     * @param command 更新命令
     */
    // 待迁移：注解值因编译期常量限制暂保持 ActionConstant.UPDATE
    @ApiAction(UPDATE)
    @AuditLog(module = "test_management", action = "case_update", targetType = "test_case")
    @Operation(summary = "更新测试用例", description = "按用例 ID 更新用例主体信息，版本号不匹配时拒绝写入")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "更新完成"),
            @ApiResponse(responseCode = "400", description = "用例参数校验失败")
    })
    public void update(@AuditTargetId UpdateTestCaseCommand command) {
        testCaseCommandService.update(command);
    }

    /**
     * 删除测试用例
     *
     * @param command 删除命令
     */
    // 待迁移：注解值因编译期常量限制暂保持 ActionConstant.DELETE
    @ApiAction(DELETE)
    @AuditLog(module = "test_management", action = "case_delete", targetType = "test_case")
    @Operation(summary = "删除测试用例", description = "按用例 ID 逻辑删除用例，关联数据由应用层保证一致")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "删除完成"),
            @ApiResponse(responseCode = "400", description = "用例参数校验失败")
    })
    public void delete(@AuditTargetId DeleteTestCaseCommand command) {
        testCaseCommandService.delete(command);
    }
}
