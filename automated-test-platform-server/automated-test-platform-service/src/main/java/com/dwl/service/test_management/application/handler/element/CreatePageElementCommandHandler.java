package com.dwl.service.test_management.application.handler.element;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SourceType;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.transaction.IndependentTransactionExecutor;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.test_management.aggregate.PageElement;
import com.dwl.model.domain.test_management.repository.PageElementRepository;
import com.dwl.service.test_management.application.command.element.PageElementCreateCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

/**
 * 创建页面元素命令处理器
 * <p>
 * 流程：校验编码唯一 -> 聚合根工厂方法 -> 补齐备份定位与描述 -> 仓储保存。
 * 校验与保存放在独立事务中执行，唯一键冲突时只回滚本次写入，由本方法在事务之外翻译成业务异常
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        创建页面元素命令处理器
        
        流程：校验编码唯一 -> 聚合根工厂方法 -> 补齐备份定位与描述 -> 仓储保存。校验与保存放在独立事务中执行，唯一键冲突时只回滚本次写入，由本方法在事务之外翻译成业务异常
        """)
public class CreatePageElementCommandHandler {

    private final PageElementRepository pageElementRepository;
    private final IndependentTransactionExecutor independentTransactionExecutor;

    /**
     * 处理创建页面元素命令
     *
     * @param command 创建页面元素命令
     * @return 新元素 ID
     */
    public Long handle(PageElementCreateCommand command) {
        try {
            return independentTransactionExecutor.execute(() -> create(command));
        } catch (DuplicateKeyException exception) {
            log.warn("页面元素编码或定位符已被并发写入占用：elementCode={}", command.getElementCode());
            throw new BusinessException(ErrorCode.ELEMENT_LOCATOR_EXISTS);
        }
    }

    /**
     * 在独立事务中创建页面元素
     *
     * @param command 创建页面元素命令
     * @return 新元素 ID
     */
    private Long create(PageElementCreateCommand command) {
        // 1. 校验元素编码唯一
        if (pageElementRepository.existsByElementCode(command.getElementCode())) {
            throw new BusinessException(ErrorCode.ELEMENT_CODE_EXISTS);
        }

        // 2. 工厂方法创建聚合根
        String source = StringUtils.isNotNull(command.getSource())
                ? command.getSource() : SourceType.MANUAL.getCode();
        PageElement pageElement = PageElement.create(command.getElementCode(), command.getElementName(),
                command.getPageName(), command.getLocatorType(), command.getLocatorValue(), source);

        // 3. 补齐备份定位与描述
        pageElement.updateInfo(command.getElementName(), command.getPageName(),
                command.getBackupLocatorType(), command.getBackupLocatorValue(), command.getDescription());

        // 4. 校验页面内主定位符唯一：同一页面 + 定位类型 + 定位值
        if (pageElementRepository.existsByLocator(pageElement.getPageName(), pageElement.getLocatorType(),
                pageElement.getLocatorValue(), null)) {
            throw new BusinessException(ErrorCode.ELEMENT_LOCATOR_EXISTS);
        }

        // 5. 仓储保存，并发写入由页面定位唯一索引兜底
        pageElementRepository.save(pageElement);
        log.info("页面元素已创建：id={}，elementCode={}", pageElement.getId(), pageElement.getElementCode());
        return pageElement.getId();
    }
}
