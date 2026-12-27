package com.dwl.dao.execution.infrastructure.acl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.EnableStatus;
import com.dwl.common.enums.execution.warning.ExecutionWarningType;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.common.crypto.EnvVariableCipher;
import com.dwl.dao.system.mapper.environment.EnvironmentMapper;
import com.dwl.dao.system.mapper.envvariable.EnvVariableMapper;
import com.dwl.dao.test_management.mapper.dataset.CaseDataSetRelationMapper;
import com.dwl.dao.test_management.mapper.dataset.TestDataSetMapper;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.model.domain.execution.port.context.CaseExecutionContext;
import com.dwl.model.domain.execution.port.context.EnvironmentContext;
import com.dwl.model.domain.execution.port.environment.ExecutionEnvironmentPort;
import com.dwl.model.domain.system.aggregate.EnvVariable;
import com.dwl.model.domain.system.aggregate.Environment;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import com.dwl.model.domain.test_management.entity.CaseDataSetRelation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.*;
import java.util.stream.Collectors;

import static com.dwl.common.constant.execution.ExecutionConstant.BASE_URL_KEY;

/**
 * 执行环境上下文 ACL
 * <p>
 * 实现执行管控域的 ExecutionEnvironmentPort，跨域读取系统域环境与测试管理域的变量、用例前置与数据集，
 * 只返回读模型，不暴露任何聚合根；敏感变量在组装上下文时解密。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class ExecutionEnvironmentAcl implements ExecutionEnvironmentPort {

    private final EnvironmentMapper environmentMapper;
    private final EnvVariableMapper envVariableMapper;
    private final TestCaseMapper testCaseMapper;
    private final CaseDataSetRelationMapper caseDataSetRelationMapper;
    private final TestDataSetMapper testDataSetMapper;
    private final ObjectMapper objectMapper;
    private final EnvVariableCipher envVariableCipher;

    /**
     * 查询环境上下文
     *
     * @param envId 环境 ID
     * @return 环境上下文
     */
    @Override
    public Optional<EnvironmentContext> findEnvironment(Long envId) {
        if (Objects.isNull(envId)) {
            return Optional.empty();
        }
        Environment environment = environmentMapper.selectById(envId);
        if (Objects.isNull(environment)) {
            return Optional.empty();
        }

        // 全局变量先合并，环境级变量后覆盖
        List<EnvVariable> rows = envVariableMapper.selectList(new LambdaQueryWrapper<EnvVariable>()
                .and(wrapper -> wrapper.eq(EnvVariable::getEnvId, envId)
                        .or().isNull(EnvVariable::getEnvId))
                .orderByAsc(EnvVariable::getId));
        Map<String, String> variables = new HashMap<>();
        if (StringUtils.isNotNull(environment.getBaseUrl())) {
            variables.put(BASE_URL_KEY, environment.getBaseUrl());
        }
        rows.stream()
                .filter(row -> Objects.isNull(row.getEnvId()))
                .forEach(row -> variables.put(row.getVarKey(), envVariableCipher.decrypt(row.getVarValue())));
        rows.stream()
                .filter(row -> Objects.nonNull(row.getEnvId()))
                .forEach(row -> variables.put(row.getVarKey(), envVariableCipher.decrypt(row.getVarValue())));

        List<String> secretKeys = rows.stream()
                .filter(row -> Boolean.TRUE.equals(row.getIsSecret()))
                .map(EnvVariable::getVarKey)
                .distinct()
                .toList();

        return Optional.of(new EnvironmentContext(
                environment.getId(), environment.getEnvCode(), environment.getEnvName(),
                environment.getBaseUrl(), environment.getStatus(), variables, secretKeys));
    }

    /**
     * 查询默认启用环境 ID
     *
     * @return 默认启用环境 ID，没有启用环境时返回空
     */
    @Override
    public Optional<Long> findDefaultEnabledEnvironmentId() {
        List<Environment> environments = environmentMapper.selectList(new LambdaQueryWrapper<Environment>()
                .eq(Environment::getStatus, EnableStatus.ENABLED.getValue())
                .orderByAsc(Environment::getId)
                .last("LIMIT 1"));
        if (Objects.isNull(environments) || environments.isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(environments.getFirst().getId());
    }

    /**
     * 批量查询用例上下文
     *
     * @param caseIds 用例 ID 集合
     * @return 用例 ID 到上下文的映射
     */
    @Override
    public Map<Long, CaseExecutionContext> findCaseContexts(Collection<Long> caseIds) {
        if (Objects.isNull(caseIds) || caseIds.isEmpty()) {
            return Map.of();
        }
        List<TestCase> cases = testCaseMapper.selectList(new LambdaQueryWrapper<TestCase>()
                .in(TestCase::getId, caseIds));
        if (cases.isEmpty()) {
            return Map.of();
        }

        List<Long> existingCaseIds = cases.stream().map(TestCase::getId).toList();
        Map<Long, List<Long>> dataSetIdsByCase = caseDataSetRelationMapper.selectList(
                        new LambdaQueryWrapper<CaseDataSetRelation>().in(CaseDataSetRelation::getCaseId, existingCaseIds)
                                .orderByAsc(CaseDataSetRelation::getId))
                .stream().collect(Collectors.groupingBy(CaseDataSetRelation::getCaseId,
                        Collectors.mapping(CaseDataSetRelation::getDataSetId, Collectors.toList())));
        Map<Long, TestDataSet> dataSetMap = loadDataSets(dataSetIdsByCase);

        Map<Long, CaseExecutionContext> contexts = new HashMap<>();
        for (TestCase testCase : cases) {
            List<Long> dataSetIds = dataSetIdsByCase.getOrDefault(testCase.getId(), List.of());
            List<String> warnings = new ArrayList<>();
            Long dataSetId = dataSetIds.isEmpty() ? null : dataSetIds.getFirst();
            if (dataSetIds.size() > 1) {
                // 多份数据集只取最早绑定的一份，其余通过告警提示
                warnings.add(ExecutionWarningType.MULTIPLE_DATA_SETS.getCode());
            }

            TestDataSet dataSet = Objects.isNull(dataSetId) ? null : dataSetMap.get(dataSetId);
            if (Objects.nonNull(dataSetId) && Objects.isNull(dataSet)) {
                warnings.add(ExecutionWarningType.DATA_SET_MISSING.getCode());
            }
            Map<String, Object> caseData = parseCaseData(dataSet, warnings);

            contexts.put(testCase.getId(), new CaseExecutionContext(
                    testCase.getId(), testCase.getEnvId(), testCase.getPreCondition(),
                    dataSetId, Objects.isNull(dataSet) ? null : dataSet.getSetName(),
                    caseData, List.copyOf(warnings)));
        }
        return contexts;
    }

    /**
     * 批量加载数据集
     *
     * @param dataSetIdsByCase 按用例分组的数据集 ID
     * @return 数据集 ID 到数据集的映射
     */
    private Map<Long, TestDataSet> loadDataSets(Map<Long, List<Long>> dataSetIdsByCase) {
        Set<Long> dataSetIds = dataSetIdsByCase.values().stream()
                .flatMap(List::stream)
                .collect(Collectors.toSet());
        if (dataSetIds.isEmpty()) {
            return Map.of();
        }
        return testDataSetMapper.selectByIds(dataSetIds).stream()
                .collect(Collectors.toMap(TestDataSet::getId, dataSet -> dataSet));
    }

    /**
     * 解析数据集 JSON
     *
     * @param dataSet  数据集，可为 null
     * @param warnings 上下文告警
     * @return 数据集键值，解析失败返回空对象
     */
    private Map<String, Object> parseCaseData(TestDataSet dataSet, List<String> warnings) {
        if (Objects.isNull(dataSet) || !StringUtils.isNotNull(dataSet.getDataJson())) {
            return Map.of();
        }
        try {
            Map<String, Object> parsed = objectMapper.readValue(
                    dataSet.getDataJson(), new TypeReference<>() {
                    });
            return Objects.isNull(parsed) ? Map.of() : parsed;
        } catch (Exception exception) {
            log.warn("测试数据集 JSON 格式无效：dataSetId={}", dataSet.getId(), exception);
            warnings.add(ExecutionWarningType.DATA_SET_INVALID_JSON.getCode());
            return Map.of();
        }
    }
}