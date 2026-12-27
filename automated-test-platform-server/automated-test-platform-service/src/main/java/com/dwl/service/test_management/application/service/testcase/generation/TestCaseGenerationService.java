package com.dwl.service.test_management.application.service.testcase.generation;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.test_management.application.command.testcase.generate.GenerateTestCasesCommand;
import com.dwl.service.test_management.application.command.testcase.importing.ImportTestCasesCommand;
import com.dwl.service.test_management.application.command.testcase.merge.MergeGeneratedCaseCommand;
import com.dwl.service.test_management.application.handler.testcase.command.generation.GenerateTestCasesCommandHandler;
import com.dwl.service.test_management.application.handler.testcase.command.crud.ImportTestCasesCommandHandler;
import com.dwl.service.test_management.application.handler.testcase.command.generation.MergeGeneratedCaseCommandHandler;
import com.dwl.service.test_management.application.service.TestCaseImportParser;
import com.dwl.common.transaction.NoCollisionRetry;
import com.dwl.service.test_management.application.vo.testcase.generation.TestCaseGenerationVO;
import com.dwl.service.test_management.application.vo.testcase.importing.TestCaseImportResultVO;
import com.dwl.service.test_management.application.vo.testcase.importing.TestCaseImportTemplateVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 测试用例生成与导入应用服务
 * <p>
 * 编排 AI 生成、外部导入、导入模板和 AI 建议合并，写操作走 CommandHandler。
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        测试用例生成与导入应用服务
        
        编排 AI 生成、外部导入、导入模板和 AI 建议合并，写操作走 CommandHandler。
        """)
public class TestCaseGenerationService implements ApplicationService {

    /** 协作依赖：{@link GenerateTestCasesCommandHandler} */
    private final GenerateTestCasesCommandHandler generateTestCasesCommandHandler;
    /** 协作依赖：{@link ImportTestCasesCommandHandler} */
    private final ImportTestCasesCommandHandler importTestCasesCommandHandler;
    /** 协作依赖：{@link MergeGeneratedCaseCommandHandler} */
    private final MergeGeneratedCaseCommandHandler mergeGeneratedCaseCommandHandler;
    /** 协作依赖：{@link TestCaseImportParser} */
    private final TestCaseImportParser testCaseImportParser;
    /** 协作依赖：{@link TestCaseNoCollisionRetry} */
    private final NoCollisionRetry testCaseNoCollisionRetry;

    /**
     * AI 生成测试用例
     *
     * @param command 生成命令，preview=true 仅预览
     * @return 预览或落库结果
     */
    public TestCaseGenerationVO generate(GenerateTestCasesCommand command) {
        log.info("使用 AI 生成测试用例：moduleName={}，preview={}",
                command.getModuleName(), command.getPreview());
        return generateTestCasesCommandHandler.handle(command);
    }

    /**
     * 导入外部测试用例
     *
     * @param command 导入命令，preview=true 仅预览
     * @return 预览或落库结果报告
     */
    public TestCaseImportResultVO importCases(ImportTestCasesCommand command) {
        log.info("导入测试用例：fileName={}，format={}，preview={}",
                command.getFileName(), command.getFormat(), command.getPreview());
        return testCaseNoCollisionRetry.execute(() -> importTestCasesCommandHandler.handle(command));
    }

    /**
     * 获取用例导入模板
     *
     * @param format 模板格式 csv/json
     * @return 模板内容
     */
    public TestCaseImportTemplateVO getImportTemplate(String format) {
        log.info("查询用例导入模板：format={}", format);
        return testCaseImportParser.buildTemplate(format);
    }

    /**
     * 合并 AI 建议用例
     *
     * @param command 合并命令
     */
    public void mergeGenerated(MergeGeneratedCaseCommand command) {
        log.info("将 AI 建议合并到用例：caseId={}，expectedVersion={}",
                command.getCaseId(), command.getExpectedVersion());
        mergeGeneratedCaseCommandHandler.handle(command);
    }
}
