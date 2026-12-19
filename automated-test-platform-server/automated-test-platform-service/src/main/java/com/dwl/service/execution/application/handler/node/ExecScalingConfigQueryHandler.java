package com.dwl.service.execution.application.handler.node;

import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.execution.aggregate.ExecScalingConfig;
import com.dwl.model.domain.execution.repository.ExecScalingConfigRepository;
import com.dwl.service.execution.application.vo.scaling.ExecScalingConfigVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 执行节点弹性伸缩配置查询处理器
 * <p>
 * CQRS 读操作，配置未初始化时返回默认值
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        执行节点弹性伸缩配置查询处理器
        
        CQRS 读操作，配置未初始化时返回默认值
        """)
public class ExecScalingConfigQueryHandler {

    private final ExecScalingConfigRepository execScalingConfigRepository;

    /**
     * 处理伸缩配置查询
     *
     * @return 伸缩配置
     */
    public ExecScalingConfigVO handle() {
        ExecScalingConfig config = execScalingConfigRepository.find();
        if (Objects.isNull(config)) {
            config = ExecScalingConfig.defaults();
        }
        return BeanCopyUtils.copy(config, ExecScalingConfigVO.class);
    }
}
