package com.dwl.service.test_management.application.service.testcase.relation;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.test_management.application.command.testcase.tag.BatchBindCaseTagsCommand;
import com.dwl.service.test_management.application.command.testcase.tag.BindCaseTagsCommand;
import com.dwl.service.test_management.application.command.testcase.tag.UnbindCaseTagsCommand;
import com.dwl.service.test_management.application.handler.testcase.command.tag.BatchBindCaseTagsCommandHandler;
import com.dwl.service.test_management.application.handler.testcase.command.tag.BindCaseTagsCommandHandler;
import com.dwl.service.test_management.application.handler.testcase.command.tag.UnbindCaseTagsCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 测试用例标签关联应用服务
 * <p>
 * 只编排用例标签的绑定、批量绑定与解绑，重复绑定保持幂等。
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        测试用例标签关联应用服务
        
        只编排用例标签的绑定、批量绑定与解绑，重复绑定保持幂等。
        """)
public class TestCaseTagService implements ApplicationService {

    /** 协作依赖：{@link BindCaseTagsCommandHandler} */
    private final BindCaseTagsCommandHandler bindCaseTagsCommandHandler;
    /** 协作依赖：{@link BatchBindCaseTagsCommandHandler} */
    private final BatchBindCaseTagsCommandHandler batchBindCaseTagsCommandHandler;
    /** 协作依赖：{@link UnbindCaseTagsCommandHandler} */
    private final UnbindCaseTagsCommandHandler unbindCaseTagsCommandHandler;

    /**
     * 绑定用例标签（追加，重复绑定幂等）
     *
     * @param command 绑定用例标签命令
     */
    public void bindTags(BindCaseTagsCommand command) {
        log.info("绑定用例标签：caseId={}，tagIds={}", command.getCaseId(), command.getTagIds());
        bindCaseTagsCommandHandler.handle(command);
    }

    /**
     * 批量绑定用例标签（追加，重复绑定幂等）
     *
     * @param command 批量绑定用例标签命令
     * @return 实际绑定用例数
     */
    public int batchBindTags(BatchBindCaseTagsCommand command) {
        log.info("批量绑定用例标签：caseIds={}，tagIds={}",
                command.getCaseIds(), command.getTagIds());
        return batchBindCaseTagsCommandHandler.handle(command);
    }

    /**
     * 解绑用例标签（tagId 为空表示清空全部）
     *
     * @param command 解绑用例标签命令
     */
    public void unbindTags(UnbindCaseTagsCommand command) {
        log.info("解绑用例标签：caseId={}，tagId={}", command.getCaseId(), command.getTagId());
        unbindCaseTagsCommandHandler.handle(command);
    }
}
