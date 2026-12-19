package com.dwl.service.test_management.application.handler.element;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.aggregate.PageElement;
import com.dwl.model.domain.test_management.repository.PageElementRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除页面元素命令处理器
 * <p>
 * 逻辑删除：先校验元素存在，再交由仓储执行 MyBatis-Plus 逻辑删除
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        删除页面元素命令处理器
        
        逻辑删除：先校验元素存在，再交由仓储执行 MyBatis-Plus 逻辑删除
        """)
public class DeletePageElementCommandHandler {

    private final PageElementRepository pageElementRepository;

    /**
     * 处理删除页面元素命令
     *
     * @param id 元素 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(Long id) {
        PageElement pageElement = pageElementRepository.findById(id);
        if (Objects.isNull(pageElement)) {
            throw new BusinessException(ErrorCode.ELEMENT_NOT_FOUND);
        }
        pageElementRepository.deleteById(pageElement.getId());
        log.info("页面元素已逻辑删除：id={}，elementCode={}",
                pageElement.getId(), pageElement.getElementCode());
    }
}
