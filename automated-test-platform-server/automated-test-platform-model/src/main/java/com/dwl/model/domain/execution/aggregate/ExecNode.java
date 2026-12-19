package com.dwl.model.domain.execution.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.BrowserType;
import com.dwl.common.enums.execution.ExecNodeStatus;
import com.dwl.common.exception.BusinessException;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 执行节点聚合根
 * <p>
 * 执行管控域的聚合根，管理 Playwright 执行节点的注册和心跳状态
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("exec_node")
@Schema(description = """
        执行节点聚合根
        
        执行管控域的聚合根，管理 Playwright 执行节点的注册和心跳状态
        """)
public class ExecNode extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 节点名称
     */
    @Schema(description = "节点名称",
            example = "node-01")
    private String nodeName;

    /**
     * 节点地址
     */
    @Schema(description = "节点地址",
            example = "192.168.1.100")
    private String nodeHost;

    /**
     * 节点端口
     */
    @Schema(description = "节点端口",
            example = "4444")
    private Integer nodePort;

    /**
     * 支持浏览器类型
     */
    @Schema(description = "支持浏览器类型",
            example = "chromium, firefox")
    private String browserTypes;

    /**
     * 最大并发数
     */
    @Schema(description = "最大并发数",
            example = "2")
    private Integer maxConcurrent;

    /**
     * 状态
     */
    @Schema(description = "状态",
            example = "healthy",
            implementation = ExecNodeStatus.class)
    private String status;

    /**
     * 最后心跳时间
     */
    @Schema(description = "最后心跳时间")
    private LocalDateTime lastHeartbeat;

    /**
     * 更新时间
     */

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：注册执行节点
     *
     * @param nodeName      节点名称
     * @param nodeHost      节点地址
     * @param nodePort      节点端口
     * @param browserTypes  支持浏览器类型
     * @param maxConcurrent 最大并发数
     * @return 新执行节点
     */
    public static ExecNode register(String nodeName, String nodeHost, Integer nodePort,
                                    String browserTypes, Integer maxConcurrent) {
        if (Objects.isNull(nodeName) || nodeName.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "节点名称不能为空");
        }
        validateRegistration(nodeHost, nodePort, maxConcurrent);
        return ExecNode.builder()
                .nodeName(nodeName).nodeHost(nodeHost).nodePort(nodePort)
                .browserTypes(defaultBrowserTypes(browserTypes))
                .maxConcurrent(Objects.isNull(maxConcurrent) ? 1 : maxConcurrent)
                .status(ExecNodeStatus.HEALTHY.getCode())
                .lastHeartbeat(LocalDateTime.now()).build();
    }

    /**
     * 校验注册参数
     *
     * @param host          节点地址
     * @param port          节点端口
     * @param maxConcurrent 最大并发数
     */
    private static void validateRegistration(String host, Integer port, Integer maxConcurrent) {
        if (Objects.isNull(host) || host.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "节点地址不能为空");
        }
        if (Objects.isNull(port) || port < 1 || port > 65535) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "节点端口必须在 1 到 65535 之间");
        }
        if (Objects.nonNull(maxConcurrent) && maxConcurrent < 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "节点最大并发数必须大于 0");
        }
    }

    /**
     * 浏览器类型默认值
     *
     * @param browserTypes 支持浏览器类型
     * @return 非空浏览器类型
     */
    private static String defaultBrowserTypes(String browserTypes) {
        return Objects.isNull(browserTypes) || browserTypes.isBlank() ? BrowserType.CHROMIUM.getCode() : browserTypes;
    }

    /**
     * 重新注册节点
     * <p>
     * 同一节点名称重复注册时更新地址、端口与能力，并刷新心跳，复用原记录
     *
     * @param host          节点地址
     * @param port          节点端口
     * @param browserTypes  支持浏览器类型
     * @param maxConcurrent 最大并发数
     */
    public void reRegister(String host, Integer port, String browserTypes, Integer maxConcurrent) {
        validateRegistration(host, port, maxConcurrent);
        this.nodeHost = host;
        this.nodePort = port;
        this.browserTypes = defaultBrowserTypes(browserTypes);
        this.maxConcurrent = Objects.isNull(maxConcurrent) ? 1 : maxConcurrent;
        heartbeat();
    }

    /**
     * 更新节点基本信息
     * <p>
     * 只修改名称、地址、端口、浏览器类型与最大并发，不改变当前状态与心跳时间
     *
     * @param nodeName      节点名称
     * @param host          节点地址
     * @param port          节点端口
     * @param browserTypes  支持浏览器类型
     * @param maxConcurrent 最大并发数
     */
    public void updateBasicInfo(String nodeName, String host, Integer port,
                                String browserTypes, Integer maxConcurrent) {
        if (Objects.isNull(nodeName) || nodeName.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "节点名称不能为空");
        }
        validateRegistration(host, port, maxConcurrent);
        this.nodeName = nodeName;
        this.nodeHost = host;
        this.nodePort = port;
        this.browserTypes = defaultBrowserTypes(browserTypes);
        if (Objects.nonNull(maxConcurrent)) {
            this.maxConcurrent = maxConcurrent;
        }
    }

    /**
     * 发送心跳
     * <p>
     * 只刷新最后心跳时间并将非停用节点恢复为 healthy；人工停用的节点保持停用，
     * 避免停用状态被心跳复活
     */
    public void heartbeat() {
        this.lastHeartbeat = LocalDateTime.now();
        if (!ExecNodeStatus.DISABLED.getCode().equals(this.status)) {
            this.status = ExecNodeStatus.HEALTHY.getCode();
        }
    }

    /**
     * 标记为忙碌
     */
    public void markBusy() {
        this.status = ExecNodeStatus.BUSY.getCode();
    }

    /**
     * 标记为离线
     */
    public void markOffline() {
        this.status = ExecNodeStatus.OFFLINE.getCode();
    }

    /**
     * 人工停用节点
     * <p>
     * 停用后节点不参与派发，心跳只刷新最后心跳时间而不恢复状态
     */
    public void disable() {
        this.status = ExecNodeStatus.DISABLED.getCode();
    }

    /**
     * 人工启用节点
     * <p>
     * 仅在停用状态下恢复为 healthy，其余状态保持不变
     */
    public void enable() {
        if (ExecNodeStatus.DISABLED.getCode().equals(this.status)) {
            this.status = ExecNodeStatus.HEALTHY.getCode();
        }
    }

}
