package com.dwl.web.crud;

import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * 通用增删改查资源定义
 *
 * @param name           资源名称
 * @param readAuthority  读权限
 * @param writeAuthority 写权限
 * @param queryType      列表查询类型
 * @param createType     创建命令类型
 * @param updateType     更新命令类型
 * @param lister         列表查询函数
 * @param creator        创建函数
 * @param updater        更新函数
 * @param deleter        删除函数
 * @Author ByDWL
 */
public record CrudResource(
        String name,
        String readAuthority,
        String writeAuthority,
        Class<?> queryType,
        Class<?> createType,
        Class<?> updateType,
        Function<Object, Object> lister,
        Function<Object, Object> creator,
        BiConsumer<Long, Object> updater,
        Function<Long, Object> deleter) {
}
