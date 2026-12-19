package com.dwl.service.test_management.application.handler.dataset;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SourceType;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.common.util.json.JsonUtils;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import com.dwl.model.domain.test_management.repository.TestDataSetRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.test_management.application.command.dataset.TestDataSetCreateCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.util.Objects;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.DATA_SET_INVALID_JSON_MESSAGE;

/**
 * 创建测试数据集命令处理器
 * <p>
 * 流程：校验数据内容为 JSON 对象 -> 聚合根工厂方法 -> 仓储保存
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        创建测试数据集命令处理器
        
        流程：校验数据内容为 JSON 对象 -> 聚合根工厂方法 -> 仓储保存
        """)
public class CreateTestDataSetCommandHandler {

    private final TestDataSetRepository testDataSetRepository;

    /**
     * 处理创建测试数据集命令
     *
     * @param command 创建测试数据集命令
     * @return 新数据集 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(TestDataSetCreateCommand command) {
        // 1. 校验数据内容必须是合法的 JSON 对象
        requireJsonObject(command.getDataJson());

        // 2. 工厂方法创建聚合根
        String source = StringUtils.isNotNull(command.getSource())
                ? command.getSource() : SourceType.MANUAL.getCode();
        TestDataSet testDataSet = TestDataSet.create(command.getSetName(), command.getDescription(),
                command.getDataJson(), source, SecurityUtil.getCurrentUserId());

        // 3. 仓储保存
        testDataSetRepository.save(testDataSet);
        log.info("测试数据集已创建：id={}，setName={}", testDataSet.getId(), testDataSet.getSetName());
        return testDataSet.getId();
    }

    /**
     * 校验数据内容为 JSON 对象
     *
     * @param dataJson JSON 字符串
     */
    private void requireJsonObject(String dataJson) {
        try {
            JsonNode node = JsonUtils.defaultMapper().readTree(dataJson);
            if (Objects.isNull(node) || !node.isObject()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, DATA_SET_INVALID_JSON_MESSAGE);
            }
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, DATA_SET_INVALID_JSON_MESSAGE);
        }
    }
}