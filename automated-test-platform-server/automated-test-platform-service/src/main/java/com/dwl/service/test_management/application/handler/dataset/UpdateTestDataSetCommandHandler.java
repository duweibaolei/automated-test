package com.dwl.service.test_management.application.handler.dataset;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.json.JsonUtils;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import com.dwl.model.domain.test_management.repository.TestDataSetRepository;
import com.dwl.service.test_management.application.command.dataset.TestDataSetUpdateCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.util.Objects;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.DATA_SET_INVALID_JSON_MESSAGE;

/**
 * 更新测试数据集命令处理器
 * <p>
 * 流程：加载聚合根 -> 校验数据内容为 JSON 对象 -> 更新信息与数据 -> 仓储保存
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        更新测试数据集命令处理器
        
        流程：加载聚合根 -> 校验数据内容为 JSON 对象 -> 更新信息与数据 -> 仓储保存
        """)
public class UpdateTestDataSetCommandHandler {

    private final TestDataSetRepository testDataSetRepository;

    /**
     * 处理更新测试数据集命令
     *
     * @param id      数据集 ID
     * @param command 更新测试数据集命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(Long id, TestDataSetUpdateCommand command) {
        // 1. 加载聚合根
        TestDataSet testDataSet = testDataSetRepository.findById(id);
        if (Objects.isNull(testDataSet)) {
            throw new BusinessException(ErrorCode.DATA_SET_NOT_FOUND);
        }

        // 2. 校验数据内容必须是合法的 JSON 对象
        requireJsonObject(command.getDataJson());

        // 3. 聚合根内完成信息与数据更新
        testDataSet.updateInfo(command.getSetName(), command.getDescription(), command.getSource());
        testDataSet.updateData(command.getDataJson());

        // 4. 仓储保存
        testDataSetRepository.save(testDataSet);
        log.info("测试数据集已更新：id={}，setName={}", testDataSet.getId(), testDataSet.getSetName());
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