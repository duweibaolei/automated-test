package com.dwl.service.test_management.application.handler.element;

import com.dwl.common.enums.EnableStatus;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.transaction.IndependentTransactionExecutor;
import com.dwl.model.domain.test_management.aggregate.PageElement;
import com.dwl.model.domain.test_management.repository.PageElementRepository;
import com.dwl.service.test_management.application.command.element.PageElementUpdateCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 更新页面元素命令处理器
 * <p>
 * 流程：加载聚合根 -> 更新定位方式 -> 更新基本信息 -> 可选状态变更 -> 仓储保存。
 * 加载与保存放在独立事务中执行，唯一键冲突时只回滚本次写入，由本方法在事务之外翻译成业务异常
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        更新页面元素命令处理器
        
        流程：加载聚合根 -> 更新定位方式 -> 更新基本信息 -> 可选状态变更 -> 仓储保存。加载与保存放在独立事务中执行，唯一键冲突时只回滚本次写入，由本方法在事务之外翻译成业务异常
        """)
public class UpdatePageElementCommandHandler {

    private final PageElementRepository pageElementRepository;
    private final IndependentTransactionExecutor independentTransactionExecutor;

    /**
     * 处理更新页面元素命令
     *
     * @param id      元素 ID
     * @param command 更新页面元素命令
     */
    public void handle(Long id, PageElementUpdateCommand command) {
        try {
            independentTransactionExecutor.executeWithoutResult(() -> update(id, command));
        } catch (DuplicateKeyException exception) {
            log.warn("页面元素定位符已被并发写入占用：id={}", id);
            throw new BusinessException(ErrorCode.ELEMENT_LOCATOR_EXISTS);
        }
    }

    /**
     * 在独立事务中更新页面元素
     *
     * @param id      元素 ID
     * @param command 更新页面元素命令
     */
    private void update(Long id, PageElementUpdateCommand command) {
        // 1. 加载聚合根
        PageElement pageElement = pageElementRepository.findById(id);
        if (Objects.isNull(pageElement)) {
            throw new BusinessException(ErrorCode.ELEMENT_NOT_FOUND);
        }

        // 2. 聚合根内完成定位与信息更新
        pageElement.updateLocator(command.getLocatorType(), command.getLocatorValue());
        pageElement.updateInfo(command.getElementName(), command.getPageName(),
                command.getBackupLocatorType(), command.getBackupLocatorValue(), command.getDescription());

        // 3. 校验页面内主定位符唯一，排除自身
        if (pageElementRepository.existsByLocator(pageElement.getPageName(), pageElement.getLocatorType(),
                pageElement.getLocatorValue(), pageElement.getId())) {
            throw new BusinessException(ErrorCode.ELEMENT_LOCATOR_EXISTS);
        }

        // 4. 可选状态变更
        if (Objects.nonNull(command.getStatus())) {
            if (EnableStatus.isEnabled(command.getStatus())) {
                pageElement.enable();
            } else {
                pageElement.disable();
            }
        }

        // 5. 仓储保存，并发写入由页面定位唯一索引兜底
        pageElementRepository.save(pageElement);
        log.info("页面元素已更新：id={}，status={}", pageElement.getId(), pageElement.getStatus());
    }
}
