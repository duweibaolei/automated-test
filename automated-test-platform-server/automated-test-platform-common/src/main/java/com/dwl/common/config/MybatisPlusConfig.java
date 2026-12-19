package com.dwl.common.config;


import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.dwl.common.constant.common.PageConstant;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 统一插件配置
 *
 * @Author ByDWL
 */
@Configuration
@Schema(description = "MyBatis-Plus 统一插件配置")
public class MybatisPlusConfig {

    /**
     * 注册 MyBatis-Plus 拦截器链
     *
     * @return MyBatis-Plus 拦截器
     */
    @Bean
    @Schema(description = "MyBatis-Plus 拦截器链")
    public MybatisPlusInterceptor mybatisPlusInterceptor() {

        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 乐观锁插件：处理实体上的 @Version, 以影响行数判定并发冲突
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());

        // 分页插件
        PaginationInnerInterceptor paginationInterceptor = new PaginationInnerInterceptor(DbType.MYSQL);
        paginationInterceptor.setMaxLimit((long) PageConstant.MAX_PAGE_SIZE);

        interceptor.addInnerInterceptor(paginationInterceptor);
        return interceptor;
    }
}
