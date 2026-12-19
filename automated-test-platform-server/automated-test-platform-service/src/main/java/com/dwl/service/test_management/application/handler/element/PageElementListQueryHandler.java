package com.dwl.service.test_management.application.handler.element;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.test_management.mapper.element.PageElementMapper;
import com.dwl.model.domain.test_management.aggregate.PageElement;
import com.dwl.service.test_management.application.assembler.PageElementVoAssembler;
import com.dwl.service.test_management.application.vo.element.PageElementVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 页面元素列表查询处理器
 * <p>
 * CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        页面元素列表查询处理器
        
        CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型
        """)
public class PageElementListQueryHandler {

    private final PageElementMapper pageElementMapper;

    /**
     * 处理页面元素列表查询
     *
     * @return 页面元素列表
     */
    public List<PageElementVO> handle() {
        List<PageElement> elements = pageElementMapper.selectList(
                new LambdaQueryWrapper<PageElement>().orderByDesc(PageElement::getCreatedAt));
        return elements.stream().map(PageElementVoAssembler::toVO).toList();
    }
}
