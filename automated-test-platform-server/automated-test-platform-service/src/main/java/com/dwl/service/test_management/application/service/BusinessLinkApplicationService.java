package com.dwl.service.test_management.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.test_management.application.command.link.BusinessLinkCreateCommand;
import com.dwl.service.test_management.application.command.link.BusinessLinkUpdateCommand;
import com.dwl.service.test_management.application.command.link.RebuildBusinessLinkCommand;
import com.dwl.service.test_management.application.handler.link.*;
import com.dwl.service.test_management.application.vo.link.BusinessLinkVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 业务链路应用服务
 * <p>
 * 测试管理域业务链路的应用服务入口，Controller 唯一依赖的对象；
 * 写操作走 CommandHandler，读操作走 QueryHandler，自身不含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        业务链路应用服务
        
        测试管理域业务链路的应用服务入口，Controller 唯一依赖的对象；
        写操作走 CommandHandler，读操作走 QueryHandler，自身不含业务规则
        """)
public class BusinessLinkApplicationService implements ApplicationService {

    /** 协作依赖：{@link CreateBusinessLinkCommandHandler} */
    private final CreateBusinessLinkCommandHandler createBusinessLinkCommandHandler;
    /** 协作依赖：{@link UpdateBusinessLinkCommandHandler} */
    private final UpdateBusinessLinkCommandHandler updateBusinessLinkCommandHandler;
    /** 协作依赖：{@link DeleteBusinessLinkCommandHandler} */
    private final DeleteBusinessLinkCommandHandler deleteBusinessLinkCommandHandler;
    /** 协作依赖：{@link RebuildBusinessLinkCommandHandler} */
    private final RebuildBusinessLinkCommandHandler rebuildBusinessLinkCommandHandler;
    /** 协作依赖：{@link BusinessLinkListQueryHandler} */
    private final BusinessLinkListQueryHandler businessLinkListQueryHandler;

    /**
     * 查询业务链路列表
     *
     * @return 业务链路列表
     */
    public List<BusinessLinkVO> list() {
        return businessLinkListQueryHandler.handle();
    }

    /**
     * 创建业务链路
     *
     * @param command 创建业务链路命令
     * @return 新链路 ID
     */
    public Long create(BusinessLinkCreateCommand command) {
        log.info("创建业务链路：linkName={}", command.getLinkName());
        return createBusinessLinkCommandHandler.handle(command);
    }

    /**
     * 更新业务链路
     *
     * @param id      链路 ID
     * @param command 更新业务链路命令
     */
    public void update(Long id, BusinessLinkUpdateCommand command) {
        log.info("更新业务链路：id={}，status={}", id, command.getStatus());
        updateBusinessLinkCommandHandler.handle(id, command);
    }

    /**
     * 删除业务链路 (逻辑删除)
     *
     * @param id 链路 ID
     */
    public void delete(Long id) {
        log.info("删除业务链路：id={}", id);
        deleteBusinessLinkCommandHandler.handle(id);
    }

    /**
     * 按变更分析重建业务链路节点
     *
     * @param command 重建命令
     * @return 同步后的节点数量
     */
    public int rebuild(RebuildBusinessLinkCommand command) {
        log.info("重建业务链路：id={}，analysisId={}", command.getLinkId(), command.getAnalysisId());
        return rebuildBusinessLinkCommandHandler.handle(command);
    }
}
