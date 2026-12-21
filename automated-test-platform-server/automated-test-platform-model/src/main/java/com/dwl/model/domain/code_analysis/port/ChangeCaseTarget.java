package com.dwl.model.domain.code_analysis.port;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 自动生成用例目标
 * <p>
 * 变更分析完成后为自动生成用例解析出的单个页面目标，由 ACL 从圈选结果与
 * 用例声明的 frontend_page 范围映射；解析不到页面时不产生目标
 *
 * @param pageUrl         页面 URL 或路径
 * @param pageDescription 页面描述
 * @param moduleName      归属模块
 * @param requirement     生成需求
 * @param changedPaths    受影响变更路径
 * @Author ByDWL
 */
@Schema(description = """
        自动生成用例目标
        
        变更分析完成后为自动生成用例解析出的单个页面目标，由 ACL 从圈选结果与
        用例声明的 frontend_page 范围映射；解析不到页面时不产生目标
        """)
public record ChangeCaseTarget(
        @Schema(description = "页面 URL 或路径") String pageUrl,
        @Schema(description = "页面描述") String pageDescription,
        @Schema(description = "归属模块") String moduleName,
        @Schema(description = "生成需求") String requirement,
        @Schema(description = "受影响变更路径") List<String> changedPaths
) {
}