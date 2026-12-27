package com.dwl.web.test_management.controller;

import com.dwl.common.audit.AuditLog;
import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.result.R;
import com.dwl.service.test_management.application.command.testcase.importing.ImportTestCasesCommand;
import com.dwl.service.test_management.application.service.testcase.generation.TestCaseGenerationService;
import com.dwl.service.test_management.application.vo.testcase.importing.TestCaseImportResultVO;
import com.dwl.service.test_management.application.vo.testcase.importing.TestCaseImportTemplateVO;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.FORMAT_CSV;

/**
 * 测试用例文件接口控制器
 * <p>
 * 仅承载不适合统一 JSON 动作入口的用例导入与模板下载，其余用例操作由统一动作入口分发。
 *
 * @Author ByDWL
 */
@ApiDomain(resource = "testCase")
@RequiredArgsConstructor
@Tag(name = "测试用例文件接口", description = """
        测试用例文件接口控制器
        
        仅承载不适合统一 JSON 动作入口的用例导入与模板下载，其余用例操作由统一动作入口分发。
        """)
public class TestCaseController implements ApiActionProvider {

    /** 协作依赖：{@link TestCaseGenerationService} */
    private final TestCaseGenerationService testCaseGenerationService;

    /**
     * 导入外部测试用例
     * <p>
     * 支持 JSON 与 CSV；preview=true 返回解析与校验结果，preview=false 落库有效行并返回报告
     *
     * @param file    导入文件
     * @param preview 是否仅预览，默认 true
     * @param format  显式格式 csv/json，为空时按扩展名识别
     * @return 导入结果报告
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_CASE_WRITE)
    @AuditLog(module = "test_management", action = "case_import", targetType = "test_case")
    @Operation(summary = "导入外部测试用例", description = "导入 JSON 或 CSV 用例文件：preview=true 仅返回解析与校验结果，preview=false 落库有效行")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "导入处理完成"),
            @ApiResponse(responseCode = "500", description = "文件为空、格式不支持或内容不合法")
    })
    public R<TestCaseImportResultVO> importTestCases(
            @RequestPart("file") MultipartFile file,
            @RequestParam(defaultValue = "true") boolean preview,
            @RequestParam(required = false) String format) {
        try {
            ImportTestCasesCommand command = ImportTestCasesCommand.builder()
                    .fileName(file.getOriginalFilename())
                    .format(format)
                    .content(file.getBytes())
                    .preview(preview)
                    .build();
            return R.ok(testCaseGenerationService.importCases(command));
        } catch (IOException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "读取导入文件失败");
        }
    }

    /**
     * 下载用例导入模板
     *
     * @param format 模板格式 csv/json，默认 csv
     * @return 模板文件
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_CASE_WRITE)
    @Operation(summary = "下载用例导入模板", description = "下载 CSV 或 JSON 用例导入模板；CSV 模板含 UTF-8 BOM，便于 Excel 正确识别中文")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "下载成功"),
            @ApiResponse(responseCode = "500", description = "模板格式不合法")
    })
    public ResponseEntity<byte[]> downloadImportTemplate(
            @RequestParam(defaultValue = FORMAT_CSV) String format) {
        TestCaseImportTemplateVO template = testCaseGenerationService.getImportTemplate(format);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(template.getContentType()));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(template.getFileName(), StandardCharsets.UTF_8)
                .build());
        headers.setContentLength(template.getContent().length);
        return new ResponseEntity<>(template.getContent(), headers, HttpStatus.OK);
    }
}
