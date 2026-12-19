package com.dwl.common.ddd;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DDD 领域服务标记接口
 * <p>
 * 领域服务封装不属于任何单个聚合根的业务逻辑，当一个业务规则涉及多个聚合根或者不适合
 * 放在聚合根上时，应该使用领域服务，领域服务是无状态的。
 *
 * @Author ByDWL
 */
@Schema(description = """
        DDD 领域服务标记接口
        
        领域服务封装不属于任何单个聚合根的业务逻辑，当一个业务规则涉及多个聚合根或者不适合
        放在聚合根上时，应该使用领域服务，领域服务是无状态的。
        """)
public interface DomainService {
}
