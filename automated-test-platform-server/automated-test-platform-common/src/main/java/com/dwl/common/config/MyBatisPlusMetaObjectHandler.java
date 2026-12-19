package com.dwl.common.config;


import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

import static com.dwl.common.constant.common.DaoConstant.FIELD_CREATED_AT;
import static com.dwl.common.constant.common.DaoConstant.FIELD_UPDATED_AT;

/**
 * Mybatis-Plus 自动填充处理器
 * <p>
 * 自动填充数据库实体字段。
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Schema(description = """
        Mybatis-Plus 自动填充处理器
        
        自动填充数据库实体字段。
        """)
public class MyBatisPlusMetaObjectHandler implements MetaObjectHandler {

    /**
     * 插入时自动填充（插入）
     *
     * @param metaObject 元对象
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        this.strictInsertFill(metaObject, FIELD_CREATED_AT, LocalDateTime.class, LocalDateTime.now());
        this.strictInsertFill(metaObject, FIELD_UPDATED_AT, LocalDateTime.class, LocalDateTime.now());
    }

    /**
     * MyBatis-Plus 自动填充（更新）
     *
     * @param metaObject 元对象
     */
    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, FIELD_UPDATED_AT, LocalDateTime.class, LocalDateTime.now());
    }
}
