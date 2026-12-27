package com.dwl.web.system.controller;

import com.dwl.common.config.ApplicationInfoProperties;
import com.dwl.common.result.R;
import com.dwl.service.system.application.vo.health.HealthVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.dwl.common.constant.CommonConstant.HEALTH_PATH;
import static com.dwl.common.constant.CommonConstant.HEALTH_STATUS_UP;

/**
 * 健康检查控制器
 * <p>
 * 提供服务健康检查端点，返回服务状态、名称和版本信息。
 *
 * @Author ByDWL
 */
@RestController
@RequestMapping(HEALTH_PATH)
@RequiredArgsConstructor
@Tag(name = "健康检查", description = """
        健康检查控制器
        
        提供服务健康检查端点，返回服务状态、名称和版本信息。
        """)
public class HealthController {

    /** 协作依赖：{@link ApplicationInfoProperties} */
    private final ApplicationInfoProperties applicationInfoProperties;

    /**
     * 服务健康检查
     *
     * @return 健康检查响应
     */
    @GetMapping
    @Operation(summary = "服务健康检查", description = "检查服务是否正常运行")
    public R<HealthVO> health() {
        HealthVO healthVO = HealthVO.builder()
                .status(HEALTH_STATUS_UP)
                .service(applicationInfoProperties.getName())
                .version(applicationInfoProperties.getVersion())
                .build();
        return R.ok(healthVO);
    }
}
