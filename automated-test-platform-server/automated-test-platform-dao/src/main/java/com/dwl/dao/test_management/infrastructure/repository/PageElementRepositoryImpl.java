package com.dwl.dao.test_management.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.test_management.mapper.element.PageElementMapper;
import com.dwl.model.domain.test_management.aggregate.PageElement;
import com.dwl.model.domain.test_management.repository.PageElementRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 页面元素仓储实现
 * <p>
 * 基础设施层，实现领域层的 PageElementRepository。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class PageElementRepositoryImpl implements PageElementRepository {

    /** 协作依赖：{@link PageElementMapper} */
    private final PageElementMapper pageElementMapper;

    /**
     * 根据 ID 查找页面元素
     *
     * @param id 元素 ID
     * @return 页面元素，未找到返回 null
     */
    @Override
    public PageElement findById(Long id) {
        return pageElementMapper.selectById(id);
    }

    /**
     * 查询全部页面元素（按创建时间倒序）
     *
     * @return 页面元素列表
     */
    @Override
    public List<PageElement> findAll() {
        return pageElementMapper.selectList(
                new LambdaQueryWrapper<PageElement>().orderByDesc(PageElement::getCreatedAt));
    }

    /**
     * 保存页面元素（新增或更新）
     *
     * @param pageElement 页面元素聚合根
     * @return 保存后的页面元素
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PageElement save(PageElement pageElement) {
        if (!pageElementMapper.insertOrUpdate(pageElement)) {
            throw new BusinessException(ErrorCode.ELEMENT_NOT_FOUND);
        }
        return pageElement;
    }

    /**
     * 根据 ID 删除页面元素（逻辑删除）
     *
     * @param id 元素 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        pageElementMapper.deleteById(id);
    }

    /**
     * 判断页面元素是否存在
     *
     * @param id 元素 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return pageElementMapper.exists(new LambdaQueryWrapper<PageElement>().eq(PageElement::getId, id));
    }

    /**
     * 判断元素编码是否存在
     *
     * @param elementCode 元素编码
     * @return 存在返回 true
     */
    @Override
    public boolean existsByElementCode(String elementCode) {
        Long count = pageElementMapper.selectCount(
                new LambdaQueryWrapper<PageElement>().eq(PageElement::getElementCode, elementCode));
        return Objects.nonNull(count) && count > 0;
    }

    /**
     * 判断页面内定位符是否已存在
     *
     * @param pageName     页面名称，可为空
     * @param locatorType  主定位类型
     * @param locatorValue 主定位值
     * @param excludeId    需要排除的元素 ID，更新时传入自身 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsByLocator(String pageName, String locatorType, String locatorValue, Long excludeId) {
        LambdaQueryWrapper<PageElement> wrapper = new LambdaQueryWrapper<PageElement>()
                .eq(PageElement::getLocatorType, locatorType)
                .eq(PageElement::getLocatorValue, locatorValue)
                .ne(Objects.nonNull(excludeId), PageElement::getId, excludeId);
        if (Objects.isNull(pageName) || pageName.isBlank()) {
            wrapper.isNull(PageElement::getPageName);
        } else {
            wrapper.eq(PageElement::getPageName, pageName);
        }
        return pageElementMapper.exists(wrapper);
    }

    /**
     * 按页面与主定位符查询页面元素
     *
     * @param pageName     页面名称，可为空
     * @param locatorType  主定位类型
     * @param locatorValue 主定位值
     * @return 页面元素，未找到返回 null
     */
    @Override
    public PageElement findByLocator(String pageName, String locatorType, String locatorValue) {
        LambdaQueryWrapper<PageElement> wrapper = new LambdaQueryWrapper<PageElement>()
                .eq(PageElement::getLocatorType, locatorType)
                .eq(PageElement::getLocatorValue, locatorValue);
        if (Objects.isNull(pageName) || pageName.isBlank()) {
            wrapper.isNull(PageElement::getPageName);
        } else {
            wrapper.eq(PageElement::getPageName, pageName);
        }
        return pageElementMapper.selectOne(wrapper.last("LIMIT 1"));
    }
}