package com.dwl.model.domain.test_management.repository;

import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.test_management.aggregate.PageElement;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 页面元素仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层。
 *
 * @Author ByDWL
 */
@Schema(description = """
        页面元素仓储接口
        
        定义在领域层，实现在基础设施层。
        """)
public interface PageElementRepository extends Repository<PageElement, Long> {

    /**
     * 查询全部页面元素（按创建时间倒序）
     *
     * @return 页面元素列表
     */
    List<PageElement> findAll();

    /**
     * 判断元素编码是否存在
     *
     * @param elementCode 元素编码
     * @return 存在返回 true
     */
    boolean existsByElementCode(String elementCode);

    /**
     * 判断页面内定位符是否已存在
     * <p>
     * 唯一口径：同一页面 + 主定位类型 + 主定位值；pageName 为空表示未归属页面的元素集合。
     *
     * @param pageName     页面名称，可为空
     * @param locatorType  主定位类型
     * @param locatorValue 主定位值
     * @param excludeId    需要排除的元素 ID，更新时传入自身 ID
     * @return 存在返回 true
     */
    boolean existsByLocator(String pageName, String locatorType, String locatorValue, Long excludeId);

    /**
     * 按页面与主定位符查询页面元素
     *
     * @param pageName     页面名称，可为空
     * @param locatorType  主定位类型
     * @param locatorValue 主定位值
     * @return 页面元素，未找到返回 null
     */
    PageElement findByLocator(String pageName, String locatorType, String locatorValue);
}
