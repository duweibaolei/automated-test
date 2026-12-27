package com.dwl.service.test_management.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.test_management.application.command.tag.CaseTagCreateCommand;
import com.dwl.service.test_management.application.command.tag.CaseTagUpdateCommand;
import com.dwl.service.test_management.application.handler.tag.CaseTagListQueryHandler;
import com.dwl.service.test_management.application.handler.tag.CreateCaseTagCommandHandler;
import com.dwl.service.test_management.application.handler.tag.DeleteCaseTagCommandHandler;
import com.dwl.service.test_management.application.handler.tag.UpdateCaseTagCommandHandler;
import com.dwl.service.test_management.application.vo.tag.CaseTagVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用例标签应用服务
 * <p>
 * 测试管理域用例标签的应用服务入口，Controller 唯一依赖的对象；
 * 写操作走 CommandHandler，读操作走 QueryHandler，自身不含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        用例标签应用服务
        
        测试管理域用例标签的应用服务入口，Controller 唯一依赖的对象；
        写操作走 CommandHandler，读操作走 QueryHandler，自身不含业务规则
        """)
public class CaseTagApplicationService implements ApplicationService {

    /** 协作依赖：{@link CreateCaseTagCommandHandler} */
    private final CreateCaseTagCommandHandler createCaseTagCommandHandler;
    /** 协作依赖：{@link UpdateCaseTagCommandHandler} */
    private final UpdateCaseTagCommandHandler updateCaseTagCommandHandler;
    /** 协作依赖：{@link DeleteCaseTagCommandHandler} */
    private final DeleteCaseTagCommandHandler deleteCaseTagCommandHandler;
    /** 协作依赖：{@link CaseTagListQueryHandler} */
    private final CaseTagListQueryHandler caseTagListQueryHandler;

    /**
     * 查询用例标签列表
     *
     * @return 用例标签列表
     */
    public List<CaseTagVO> list() {
        return caseTagListQueryHandler.handle();
    }

    /**
     * 创建用例标签
     *
     * @param command 创建用例标签命令
     * @return 新标签 ID
     */
    public Long create(CaseTagCreateCommand command) {
        log.info("创建用例标签：tagName={}", command.getTagName());
        return createCaseTagCommandHandler.handle(command);
    }

    /**
     * 更新用例标签
     *
     * @param id      标签 ID
     * @param command 更新用例标签命令
     */
    public void update(Long id, CaseTagUpdateCommand command) {
        log.info("更新用例标签：id={}，tagName={}", id, command.getTagName());
        updateCaseTagCommandHandler.handle(id, command);
    }

    /**
     * 删除用例标签 (逻辑删除)
     *
     * @param id 标签 ID
     */
    public void delete(Long id) {
        log.info("删除用例标签：id={}", id);
        deleteCaseTagCommandHandler.handle(id);
    }
}
