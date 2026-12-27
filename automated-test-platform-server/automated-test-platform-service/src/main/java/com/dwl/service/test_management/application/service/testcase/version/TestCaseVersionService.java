package com.dwl.service.test_management.application.service.testcase.version;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.test_management.application.command.testcase.version.RollbackCaseVersionCommand;
import com.dwl.service.test_management.application.handler.testcase.query.CaseVersionListQueryHandler;
import com.dwl.service.test_management.application.handler.testcase.command.version.RollbackCaseVersionCommandHandler;
import com.dwl.service.test_management.application.query.CaseVersionListQuery;
import com.dwl.service.test_management.application.vo.testcase.version.CaseVersionVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 测试用例版本应用服务
 * <p>
 * 编排版本列表查询与历史版本回滚。
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        测试用例版本应用服务
        
        编排版本列表查询与历史版本回滚。
        """)
public class TestCaseVersionService implements ApplicationService {

    /** 协作依赖：{@link CaseVersionListQueryHandler} */
    private final CaseVersionListQueryHandler caseVersionListQueryHandler;
    /** 协作依赖：{@link RollbackCaseVersionCommandHandler} */
    private final RollbackCaseVersionCommandHandler rollbackCaseVersionCommandHandler;

    /**
     * 查询用例版本列表
     *
     * @param query 用例版本列表查询
     * @return 版本视图对象列表
     */
    public List<CaseVersionVO> listVersions(CaseVersionListQuery query) {
        log.info("查询用例版本列表：caseId={}", query.getCaseId());
        return caseVersionListQueryHandler.handle(query);
    }

    /**
     * 回滚用例到指定历史版本
     *
     * @param command 用例版本回滚命令
     */
    public void rollbackVersion(RollbackCaseVersionCommand command) {
        log.info("回滚用例版本：caseId={}，version={}", command.getCaseId(), command.getVersion());
        rollbackCaseVersionCommandHandler.handle(command);
    }
}
