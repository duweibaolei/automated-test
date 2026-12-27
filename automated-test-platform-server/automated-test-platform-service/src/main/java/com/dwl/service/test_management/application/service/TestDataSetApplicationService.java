package com.dwl.service.test_management.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.test_management.application.command.dataset.TestDataSetCreateCommand;
import com.dwl.service.test_management.application.command.dataset.TestDataSetUpdateCommand;
import com.dwl.service.test_management.application.handler.dataset.CreateTestDataSetCommandHandler;
import com.dwl.service.test_management.application.handler.dataset.DeleteTestDataSetCommandHandler;
import com.dwl.service.test_management.application.handler.dataset.TestDataSetListQueryHandler;
import com.dwl.service.test_management.application.handler.dataset.UpdateTestDataSetCommandHandler;
import com.dwl.service.test_management.application.vo.dataset.TestDataSetVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 测试数据集应用服务
 * <p>
 * 测试管理域测试数据集的应用服务入口，Controller 唯一依赖的对象；
 * 写操作走 CommandHandler，读操作走 QueryHandler，自身不含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        测试数据集应用服务
        
        测试管理域测试数据集的应用服务入口，Controller 唯一依赖的对象；
        写操作走 CommandHandler，读操作走 QueryHandler，自身不含业务规则
        """)
public class TestDataSetApplicationService implements ApplicationService {

    /** 协作依赖：{@link CreateTestDataSetCommandHandler} */
    private final CreateTestDataSetCommandHandler createTestDataSetCommandHandler;
    /** 协作依赖：{@link UpdateTestDataSetCommandHandler} */
    private final UpdateTestDataSetCommandHandler updateTestDataSetCommandHandler;
    /** 协作依赖：{@link DeleteTestDataSetCommandHandler} */
    private final DeleteTestDataSetCommandHandler deleteTestDataSetCommandHandler;
    /** 协作依赖：{@link TestDataSetListQueryHandler} */
    private final TestDataSetListQueryHandler testDataSetListQueryHandler;

    /**
     * 查询测试数据集列表
     *
     * @return 测试数据集列表
     */
    public List<TestDataSetVO> list() {
        return testDataSetListQueryHandler.handle();
    }

    /**
     * 创建测试数据集
     *
     * @param command 创建测试数据集命令
     * @return 新数据集 ID
     */
    public Long create(TestDataSetCreateCommand command) {
        log.info("创建测试数据集：setName={}", command.getSetName());
        return createTestDataSetCommandHandler.handle(command);
    }

    /**
     * 更新测试数据集
     *
     * @param id      数据集 ID
     * @param command 更新测试数据集命令
     */
    public void update(Long id, TestDataSetUpdateCommand command) {
        log.info("更新测试数据集：id={}，setName={}", id, command.getSetName());
        updateTestDataSetCommandHandler.handle(id, command);
    }

    /**
     * 删除测试数据集 (逻辑删除)
     *
     * @param id 数据集 ID
     */
    public void delete(Long id) {
        log.info("删除测试数据集：id={}", id);
        deleteTestDataSetCommandHandler.handle(id);
    }
}
