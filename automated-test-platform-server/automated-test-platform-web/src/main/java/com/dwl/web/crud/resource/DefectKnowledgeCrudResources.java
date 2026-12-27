package com.dwl.web.crud.resource;

import com.dwl.service.knowledge.application.command.CreateKnowledgeBaseCommand;
import com.dwl.service.knowledge.application.command.DeleteKnowledgeBaseCommand;
import com.dwl.service.knowledge.application.command.UpdateKnowledgeBaseCommand;
import com.dwl.service.knowledge.application.query.KnowledgeBasePageQuery;
import com.dwl.service.knowledge.application.service.KnowledgeApplicationService;
import com.dwl.service.quality.application.command.CreateDefectCommand;
import com.dwl.service.quality.application.command.DefectIdCommand;
import com.dwl.service.quality.application.command.UpdateDefectCommand;
import com.dwl.service.quality.application.query.DefectPageQuery;
import com.dwl.service.quality.application.service.defect.DefectCrudService;
import com.dwl.web.crud.CrudResource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

import static com.dwl.common.constant.system.PermissionConstant.KNOWLEDGE_READ;
import static com.dwl.common.constant.system.PermissionConstant.KNOWLEDGE_WRITE;
import static com.dwl.common.constant.system.PermissionConstant.REPORT_READ;
import static com.dwl.common.constant.system.PermissionConstant.REPORT_WRITE;

/**
 * 缺陷与知识库通用 CRUD 资源定义器
 * <p>
 * 注册缺陷和知识库两个资源的列表、创建、更新和删除动作
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class DefectKnowledgeCrudResources {

    /** 协作依赖：{@link DefectCrudService} */
    private final DefectCrudService defectCrudService;
    /** 协作依赖：{@link KnowledgeApplicationService} */
    private final KnowledgeApplicationService knowledgeService;

    /**
     * 构造缺陷与知识库允许通用访问的资源映射
     *
     * @return 资源映射
     */
    public Map<String, CrudResource> resources() {
        return Map.of("defect", defectResource(), "knowledgeBase", knowledgeBaseResource());
    }

    /**
     * 构造缺陷资源登记项
     *
     * @return 缺陷资源
     */
    private CrudResource defectResource() {
        return new CrudResource("defect", REPORT_READ, REPORT_WRITE, DefectPageQuery.class,
                CreateDefectCommand.class, UpdateDefectCommand.class,
                query -> defectCrudService.pageDefects((DefectPageQuery) query),
                body -> defectCrudService.createDefect((CreateDefectCommand) body),
                (id, body) -> {
                    UpdateDefectCommand update = (UpdateDefectCommand) body;
                    update.setDefectId(id);
                    defectCrudService.updateDefect(update);
                },
                id -> {
                    defectCrudService.deleteDefect(new DefectIdCommand(id));
                    return null;
                });
    }

    /**
     * 构造知识库资源登记项
     *
     * @return 知识库资源
     */
    private CrudResource knowledgeBaseResource() {
        return new CrudResource("knowledgeBase", KNOWLEDGE_READ, KNOWLEDGE_WRITE,
                KnowledgeBasePageQuery.class, CreateKnowledgeBaseCommand.class, UpdateKnowledgeBaseCommand.class,
                query -> knowledgeService.pageKnowledgeBases((KnowledgeBasePageQuery) query),
                body -> knowledgeService.createKnowledgeBase((CreateKnowledgeBaseCommand) body),
                (id, body) -> {
                    UpdateKnowledgeBaseCommand update = (UpdateKnowledgeBaseCommand) body;
                    update.setBaseId(id);
                    knowledgeService.updateKnowledgeBase(update);
                },
                id -> {
                    knowledgeService.deleteKnowledgeBase(
                            DeleteKnowledgeBaseCommand.builder()
                                    .baseId(id).build());
                    return null;
                });
    }
}