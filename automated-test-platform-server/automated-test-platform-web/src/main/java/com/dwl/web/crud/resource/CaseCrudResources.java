package com.dwl.web.crud.resource;

import com.dwl.service.test_management.application.command.dataset.TestDataSetCreateCommand;
import com.dwl.service.test_management.application.command.dataset.TestDataSetUpdateCommand;
import com.dwl.service.test_management.application.command.element.PageElementCreateCommand;
import com.dwl.service.test_management.application.command.element.PageElementUpdateCommand;
import com.dwl.service.test_management.application.command.link.BusinessLinkCreateCommand;
import com.dwl.service.test_management.application.command.link.BusinessLinkUpdateCommand;
import com.dwl.service.test_management.application.command.tag.CaseTagCreateCommand;
import com.dwl.service.test_management.application.command.tag.CaseTagUpdateCommand;
import com.dwl.service.test_management.application.service.BusinessLinkApplicationService;
import com.dwl.service.test_management.application.service.CaseTagApplicationService;
import com.dwl.service.test_management.application.service.PageElementApplicationService;
import com.dwl.service.test_management.application.service.TestDataSetApplicationService;
import com.dwl.web.crud.CrudResource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

import static com.dwl.common.constant.system.PermissionConstant.CASE_READ;
import static com.dwl.common.constant.system.PermissionConstant.CASE_WRITE;

/**
 * 用例域通用 CRUD 资源定义器
 * <p>
 * 注册标签、页面元素、测试数据集与业务链路四个资源的列表、创建、更新和删除动作
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class CaseCrudResources {

    /** 协作依赖：{@link CaseTagApplicationService} */
    private final CaseTagApplicationService caseTagService;
    /** 协作依赖：{@link PageElementApplicationService} */
    private final PageElementApplicationService pageElementService;
    /** 协作依赖：{@link TestDataSetApplicationService} */
    private final TestDataSetApplicationService testDataSetService;
    /** 协作依赖：{@link BusinessLinkApplicationService} */
    private final BusinessLinkApplicationService businessLinkService;

    /**
     * 构造用例域允许通用访问的资源映射
     *
     * @return 资源映射
     */
    public Map<String, CrudResource> resources() {
        return Map.of(
                "caseTag", new CrudResource("caseTag", CASE_READ, CASE_WRITE, Void.class,
                        CaseTagCreateCommand.class, CaseTagUpdateCommand.class,
                        query -> caseTagService.list(),
                        body -> caseTagService.create((CaseTagCreateCommand) body),
                        (id, body) -> caseTagService.update(id, (CaseTagUpdateCommand) body),
                        id -> {
                            caseTagService.delete(id);
                            return null;
                        }),
                "pageElement", new CrudResource("pageElement", CASE_READ, CASE_WRITE, Void.class,
                        PageElementCreateCommand.class, PageElementUpdateCommand.class,
                        query -> pageElementService.list(),
                        body -> pageElementService.create((PageElementCreateCommand) body),
                        (id, body) -> pageElementService.update(id, (PageElementUpdateCommand) body),
                        id -> {
                            pageElementService.delete(id);
                            return null;
                        }),
                "testDataSet", new CrudResource("testDataSet", CASE_READ, CASE_WRITE, Void.class,
                        TestDataSetCreateCommand.class, TestDataSetUpdateCommand.class,
                        query -> testDataSetService.list(),
                        body -> testDataSetService.create((TestDataSetCreateCommand) body),
                        (id, body) -> testDataSetService.update(id, (TestDataSetUpdateCommand) body),
                        id -> {
                            testDataSetService.delete(id);
                            return null;
                        }),
                "businessLink", new CrudResource("businessLink", CASE_READ, CASE_WRITE, Void.class,
                        BusinessLinkCreateCommand.class, BusinessLinkUpdateCommand.class,
                        query -> businessLinkService.list(),
                        body -> businessLinkService.create((BusinessLinkCreateCommand) body),
                        (id, body) -> businessLinkService.update(id, (BusinessLinkUpdateCommand) body),
                        id -> {
                            businessLinkService.delete(id);
                            return null;
                        }));
    }
}