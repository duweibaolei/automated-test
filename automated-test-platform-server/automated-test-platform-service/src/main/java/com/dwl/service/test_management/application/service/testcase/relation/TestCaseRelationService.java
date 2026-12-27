package com.dwl.service.test_management.application.service.testcase.relation;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.test_management.application.command.testcase.dataset.BindCaseDataSetsCommand;
import com.dwl.service.test_management.application.command.testcase.dataset.UnbindCaseDataSetsCommand;
import com.dwl.service.test_management.application.command.testcase.link.BindCaseLinksCommand;
import com.dwl.service.test_management.application.command.testcase.link.UnbindCaseLinksCommand;
import com.dwl.service.test_management.application.handler.testcase.command.binding.BindCaseDataSetsCommandHandler;
import com.dwl.service.test_management.application.handler.testcase.command.binding.BindCaseLinksCommandHandler;
import com.dwl.service.test_management.application.handler.testcase.command.binding.UnbindCaseDataSetsCommandHandler;
import com.dwl.service.test_management.application.handler.testcase.command.binding.UnbindCaseLinksCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 测试用例链路与数据集关联应用服务
 * <p>
 * 只编排业务链路和测试数据集的绑定与解绑，重复绑定保持幂等。
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        测试用例链路与数据集关联应用服务
        
        只编排业务链路和测试数据集的绑定与解绑，重复绑定保持幂等。
        """)
public class TestCaseRelationService implements ApplicationService {

    /** 协作依赖：{@link BindCaseLinksCommandHandler} */
    private final BindCaseLinksCommandHandler bindCaseLinksCommandHandler;
    /** 协作依赖：{@link UnbindCaseLinksCommandHandler} */
    private final UnbindCaseLinksCommandHandler unbindCaseLinksCommandHandler;
    /** 协作依赖：{@link BindCaseDataSetsCommandHandler} */
    private final BindCaseDataSetsCommandHandler bindCaseDataSetsCommandHandler;
    /** 协作依赖：{@link UnbindCaseDataSetsCommandHandler} */
    private final UnbindCaseDataSetsCommandHandler unbindCaseDataSetsCommandHandler;

    /**
     * 绑定用例链路（追加，重复绑定幂等）
     *
     * @param command 绑定用例链路命令
     */
    public void bindLinks(BindCaseLinksCommand command) {
        log.info("绑定用例业务链路：caseId={}，linkIds={}", command.getCaseId(), command.getLinkIds());
        bindCaseLinksCommandHandler.handle(command);
    }

    /**
     * 解绑用例链路（linkId 为空表示清空全部）
     *
     * @param command 解绑用例链路命令
     */
    public void unbindLinks(UnbindCaseLinksCommand command) {
        log.info("解绑用例业务链路：caseId={}，linkId={}", command.getCaseId(), command.getLinkId());
        unbindCaseLinksCommandHandler.handle(command);
    }

    /**
     * 绑定用例测试数据集（追加，重复绑定幂等）
     *
     * @param command 绑定用例测试数据集命令
     */
    public void bindDataSets(BindCaseDataSetsCommand command) {
        log.info("绑定用例数据集：caseId={}，dataSetIds={}",
                command.getCaseId(), command.getDataSetIds());
        bindCaseDataSetsCommandHandler.handle(command);
    }

    /**
     * 解绑用例测试数据集（dataSetId 为空表示清空全部）
     *
     * @param command 解绑用例测试数据集命令
     */
    public void unbindDataSets(UnbindCaseDataSetsCommand command) {
        log.info("解绑用例数据集：caseId={}，dataSetId={}",
                command.getCaseId(), command.getDataSetId());
        unbindCaseDataSetsCommandHandler.handle(command);
    }
}
