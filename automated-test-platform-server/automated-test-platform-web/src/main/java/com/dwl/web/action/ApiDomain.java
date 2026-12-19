package com.dwl.web.action;

import com.dwl.common.constant.common.ActionConstant;
import org.springframework.stereotype.Component;

import java.lang.annotation.*;

/**
 * 接口动作业务域
 * <p>
 * 标注在动作提供器上，默认域为 atp；code 只用于动作分组，不作为 Spring Bean 名称。
 *
 * @Author ByDWL
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Component
public @interface ApiDomain {

    /**
     * 业务域编码
     *
     * @return 业务域编码
     */
    String code() default ActionConstant.API_DOMAIN;

    /**
     * 动作资源名，为空时由提供器类名推导；同域拆分的多个提供器可显式共用资源名
     *
     * @return 动作资源名
     */
    String resource() default "";
}
