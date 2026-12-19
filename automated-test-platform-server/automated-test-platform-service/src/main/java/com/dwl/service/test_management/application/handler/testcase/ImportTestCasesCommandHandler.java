package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.testmanagement.CaseConflictType;
import com.dwl.common.enums.testmanagement.CaseImportRowStatus;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.model.domain.test_management.service.CaseNoDomainService;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.test_management.application.command.testcase.importing.ImportTestCasesCommand;
import com.dwl.service.test_management.application.dto.TestCaseImportParseResult;
import com.dwl.service.test_management.application.dto.TestCaseImportRow;
import com.dwl.service.test_management.application.service.CaseStepDraftAssembler;
import com.dwl.service.test_management.application.service.TestCaseImportParser;
import com.dwl.service.test_management.application.vo.testcase.importing.TestCaseImportResultVO;
import com.dwl.service.test_management.application.vo.testcase.importing.TestCaseImportRowVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 外部用例导入命令处理器
 * <p>
 * 流程：解析与逐行校验 -> 按模块查询同名用例并分类 -> (预览返回 / 落库有效行) -> 组装结果报告。
 * 同名沿用 M6.3 口径：人工、混合或外部导入来源标记建议更新，纯自动来源标记自动重复，
 * 两类都不覆盖、不落库，但必须在结果中列出
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        外部用例导入命令处理器
        
        流程：解析与逐行校验 -> 按模块查询同名用例并分类 -> (预览返回 / 落库有效行) -> 组装结果报告。同名沿用 M6.3 口径：人工、混合或外部导入来源标记建议更新，纯自动来源标记自动重复，两类都不覆盖、不落库，但必须在结果中列出
        """)
public class ImportTestCasesCommandHandler {

    private final TestCaseRepository testCaseRepository;
    private final TestCaseImportParser testCaseImportParser;

    /**
     * 处理外部用例导入命令
     *
     * @param command 导入命令
     * @return 预览或落库结果报告
     */
    @Transactional(rollbackFor = Exception.class)
    public TestCaseImportResultVO handle(ImportTestCasesCommand command) {
        TestCaseImportParseResult parsed = testCaseImportParser.parse(
                command.getContent(), command.getFileName(), command.getFormat());
        Map<String, TestCase> existingByKey = loadExistingCases(parsed.getRows());

        List<TestCaseImportRowVO> rowVOs = new ArrayList<>(parsed.getRows().size());
        Set<String> seenKeys = new HashSet<>();
        for (TestCaseImportRow row : parsed.getRows()) {
            TestCaseImportRowVO rowVO = toRowVO(row);
            if (!row.isValid()) {
                rowVO.setStatus(CaseImportRowStatus.INVALID);
                rowVOs.add(rowVO);
                continue;
            }
            String key = nameKey(row.getModuleName(), row.getCaseName());
            if (!seenKeys.add(key)) {
                rowVO.setStatus(CaseImportRowStatus.INVALID);
                rowVO.get(TestCaseImportRow::getErrors).add("文件内用例名重复");
                rowVOs.add(rowVO);
                continue;
            }
            TestCase existing = existingByKey.get(key);
            if (Objects.isNull(existing)) {
                rowVO.setStatus(CaseImportRowStatus.VALID);
                rowVO.setConflictType(CaseConflictType.NONE);
            } else {
                rowVO.setStatus(isHumanMaintained(existing)
                        ? CaseImportRowStatus.SUGGEST_UPDATE : CaseImportRowStatus.DUPLICATE_AUTO);
                rowVO.setConflictType(isHumanMaintained(existing)
                        ? CaseConflictType.SUGGEST_UPDATE : CaseConflictType.DUPLICATE_AUTO);
                rowVO.setExistingCaseId(Objects.isNull(existing.getId()) ? null : String.valueOf(existing.getId()));
            }
            rowVOs.add(rowVO);
        }

        List<String> createdIds = new ArrayList<>();
        if (!isPreview(command)) {
            persistValidRows(parsed.getRows(), rowVOs, createdIds);
        }
        TestCaseImportResultVO result = buildResult(parsed.getFormat(), rowVOs, createdIds);
        log.info("用例导入完成：format={}，preview={}，total={}，valid={}，duplicates={}，invalid={}，created={}",
                result.getFormat(), isPreview(command), result.getTotalCount(), result.getValidCount(),
                result.getDuplicateCount(), result.getInvalidCount(), createdIds.size());
        return result;
    }

    /**
     * 是否仅预览
     *
     * @param command 导入命令
     * @return 预览返回 true
     */
    private boolean isPreview(ImportTestCasesCommand command) {
        return Objects.isNull(command.getPreview()) || command.getPreview();
    }

    /**
     * 按模块查询同名已有用例
     *
     * @param rows 解析行
     * @return 模块名与用例名组合到已有用例的映射
     */
    private Map<String, TestCase> loadExistingCases(List<TestCaseImportRow> rows) {
        Map<String, List<String>> namesByModule = new LinkedHashMap<>();
        for (TestCaseImportRow row : rows) {
            if (!row.isValid() || !StringUtils.isNotNull(row.getModuleName())
                    || !StringUtils.isNotNull(row.getCaseName())) {
                continue;
            }
            namesByModule.computeIfAbsent(row.getModuleName(), key -> new ArrayList<>())
                    .add(row.getCaseName());
        }
        Map<String, TestCase> existingByKey = new HashMap<>();
        for (Map.Entry<String, List<String>> entry : namesByModule.entrySet()) {
            List<TestCase> existingCases = testCaseRepository.findByModuleAndNames(
                    entry.getKey(), entry.getValue());
            for (TestCase existing : existingCases) {
                if (Objects.isNull(existing)) {
                    continue;
                }
                existingByKey.putIfAbsent(nameKey(entry.getKey(), existing.getCaseName()), existing);
            }
        }
        return existingByKey;
    }

    /**
     * 落库有效且无同名冲突的行
     *
     * @param rows       解析行
     * @param rowVOs     行结果
     * @param createdIds 输出参数，收集新用例 ID
     */
    private void persistValidRows(List<TestCaseImportRow> rows, List<TestCaseImportRowVO> rowVOs,
                                  List<String> createdIds) {
        for (int index = 0; index < rows.size(); index++) {
            TestCaseImportRowVO rowVO = rowVOs.get(index);
            if (rowVO.getStatus() != CaseImportRowStatus.VALID) {
                continue;
            }
            TestCaseImportRow row = rows.get(index);
            TestCase testCase = TestCase.create(
                    CaseNoDomainService.nextCaseNo(testCaseRepository.findMaxCaseNoNumber()), row.getCaseName(),
                    row.getModuleName(), SourceType.IMPORTED.getCode(), row.getPriority(),
                    row.getDescription(), null, null, SecurityUtil.getCurrentUserId());
            CaseStepDraftAssembler.append(testCase, row.getSteps(), row.getAssertions());
            testCaseRepository.save(testCase);
            createdIds.add(String.valueOf(testCase.getId()));
        }
    }

    /**
     * 组装结果报告
     *
     * @param format     文件格式
     * @param rowVOs     行结果
     * @param createdIds 已写入用例 ID
     * @return 结果视图
     */
    private TestCaseImportResultVO buildResult(String format, List<TestCaseImportRowVO> rowVOs,
                                               List<String> createdIds) {
        TestCaseImportResultVO result = new TestCaseImportResultVO();
        result.setFormat(format);
        result.setTotalCount(rowVOs.size());
        result.setValidCount(countByStatus(rowVOs, CaseImportRowStatus.VALID));
        result.setDuplicateCount(countByStatus(rowVOs, CaseImportRowStatus.SUGGEST_UPDATE)
                + countByStatus(rowVOs, CaseImportRowStatus.DUPLICATE_AUTO));
        result.setInvalidCount(countByStatus(rowVOs, CaseImportRowStatus.INVALID));
        result.setRows(rowVOs);
        result.setCreatedIds(createdIds);
        return result;
    }

    /**
     * 按状态统计行数
     *
     * @param rowVOs 行结果
     * @param status 目标状态
     * @return 行数
     */
    private int countByStatus(List<TestCaseImportRowVO> rowVOs, CaseImportRowStatus status) {
        return (int) rowVOs.stream().filter(rowVO -> rowVO.getStatus() == status).count();
    }

    /**
     * 解析行转结果视图
     *
     * @param row 解析行
     * @return 行结果视图
     */
    private TestCaseImportRowVO toRowVO(TestCaseImportRow row) {
        return BeanCopyUtils.copy(row, TestCaseImportRowVO.class, (source, rowVO) ->
                rowVO.set(TestCaseImportRow::getErrors, new ArrayList<>(source.getErrors())));
    }

    /**
     * 判断已有用例是否由人工参与维护
     *
     * @param existing 已有用例
     * @return 人工、混合或外部导入来源返回 true
     */
    private boolean isHumanMaintained(TestCase existing) {
        return SourceType.isHumanMaintained(existing.getSource());
    }

    /**
     * 构造模块与用例名组合键
     *
     * @param moduleName 模块名
     * @param caseName   用例名
     * @return 组合键
     */
    private String nameKey(String moduleName, String caseName) {
        return moduleName + "\u0000" + caseName;
    }
}
