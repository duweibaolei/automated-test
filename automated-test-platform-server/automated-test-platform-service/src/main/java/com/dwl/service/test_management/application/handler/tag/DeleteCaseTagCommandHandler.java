package com.dwl.service.test_management.application.handler.tag;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import com.dwl.model.domain.test_management.repository.CaseTagRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除用例标签命令处理器
 * <p>
 * 逻辑删除：先校验标签存在，再交由仓储执行 MyBatis-Plus 逻辑删除
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        删除用例标签命令处理器
        
        逻辑删除：先校验标签存在，再交由仓储执行 MyBatis-Plus 逻辑删除
        """)
public class DeleteCaseTagCommandHandler {

    private final CaseTagRepository caseTagRepository;

    /**
     * 处理删除用例标签命令
     *
     * @param id 标签 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(Long id) {
        CaseTag caseTag = caseTagRepository.findById(id);
        if (Objects.isNull(caseTag)) {
            throw new BusinessException(ErrorCode.TAG_NOT_FOUND);
        }
        caseTagRepository.deleteById(caseTag.getId());
        log.info("用例标签已逻辑删除：id={}，tagName={}", caseTag.getId(), caseTag.getTagName());
    }
}
