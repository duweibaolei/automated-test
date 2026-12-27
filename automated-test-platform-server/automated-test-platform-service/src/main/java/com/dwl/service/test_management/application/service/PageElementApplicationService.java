package com.dwl.service.test_management.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.test_management.application.command.element.PageElementCreateCommand;
import com.dwl.service.test_management.application.command.element.PageElementUpdateCommand;
import com.dwl.service.test_management.application.handler.element.CreatePageElementCommandHandler;
import com.dwl.service.test_management.application.handler.element.DeletePageElementCommandHandler;
import com.dwl.service.test_management.application.handler.element.PageElementListQueryHandler;
import com.dwl.service.test_management.application.handler.element.UpdatePageElementCommandHandler;
import com.dwl.service.test_management.application.vo.element.PageElementVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 页面元素应用服务
 * <p>
 * 测试管理域页面元素的应用服务入口，Controller 唯一依赖的对象；
 * 写操作走 CommandHandler，读操作走 QueryHandler，自身不含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        页面元素应用服务
        
        测试管理域页面元素的应用服务入口，Controller 唯一依赖的对象；
        写操作走 CommandHandler，读操作走 QueryHandler，自身不含业务规则
        """)
public class PageElementApplicationService implements ApplicationService {

    /** 协作依赖：{@link CreatePageElementCommandHandler} */
    private final CreatePageElementCommandHandler createPageElementCommandHandler;
    /** 协作依赖：{@link UpdatePageElementCommandHandler} */
    private final UpdatePageElementCommandHandler updatePageElementCommandHandler;
    /** 协作依赖：{@link DeletePageElementCommandHandler} */
    private final DeletePageElementCommandHandler deletePageElementCommandHandler;
    /** 协作依赖：{@link PageElementListQueryHandler} */
    private final PageElementListQueryHandler pageElementListQueryHandler;

    /**
     * 查询页面元素列表
     *
     * @return 页面元素列表
     */
    public List<PageElementVO> list() {
        return pageElementListQueryHandler.handle();
    }

    /**
     * 创建页面元素
     *
     * @param command 创建页面元素命令
     * @return 新元素 ID
     */
    public Long create(PageElementCreateCommand command) {
        log.info("创建页面元素：elementCode={}", command.getElementCode());
        return createPageElementCommandHandler.handle(command);
    }

    /**
     * 更新页面元素
     *
     * @param id      元素 ID
     * @param command 更新页面元素命令
     */
    public void update(Long id, PageElementUpdateCommand command) {
        log.info("更新页面元素：id={}，status={}", id, command.getStatus());
        updatePageElementCommandHandler.handle(id, command);
    }

    /**
     * 删除页面元素 (逻辑删除)
     *
     * @param id 元素 ID
     */
    public void delete(Long id) {
        log.info("删除页面元素：id={}", id);
        deletePageElementCommandHandler.handle(id);
    }
}
