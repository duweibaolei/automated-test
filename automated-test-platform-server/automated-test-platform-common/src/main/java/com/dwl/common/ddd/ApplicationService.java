package com.dwl.common.ddd;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DDD 应用服务标记接口
 * <p>
 * 应用服务是限定上下文的入口，负责编排领域对象完成用例。
 * 应用服务不包含业务规则，只做：事务控制、调度聚合根、领域服务、发布领域事件、数据转换（DTO/VO）
 * Controller 规则要求只依赖应用服务，不能直接操作领域对象
 *
 * @Author ByDWL
 */
@Schema(description = """
        DDD 应用服务标记接口
        
        应用服务是限定上下文的入口，负责编排领域对象完成用例。
        应用服务不包含业务规则，只做：事务控制、调度聚合根、领域服务、发布领域事件、数据转换（DTO/VO）
        Controller 规则要求只依赖应用服务，不能直接操作领域对象
        """)
public interface ApplicationService {
}
