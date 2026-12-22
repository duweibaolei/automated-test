/**
 * 执行过程日志发布器
 * 将节点运行状态整理为结构化日志并投递到 MQ，发布失败只告警，不影响执行结果
 *
 * @Author ByDWL
 */

import {DEFAULT_LOG_LEVEL} from '../../../constants/index.js'
import {formatLocalSecond} from '../../../shared/date-time.js'

/**
 * 创建日志发布器
 *
 * @param {object} params 依赖
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @param {Function} params.publishTransient 瞬时消息发布函数
 * @returns {object} 发布器
 */
export function createLogPublisher({config, log, publishTransient}) {
    const settings = config.log ?? {}
    // 序号取毫秒时间并保证严格递增，节点重启后仍大于前端已读位置
    let lastSeq = 0

    function nextSeq() {
        const now = Date.now()
        lastSeq = now > lastSeq ? now : lastSeq + 1
        return lastSeq
    }

    /**
     * 发布一条执行日志
     *
     * @param {object} entry 日志内容
     * @param {number} entry.executionId 执行记录 ID
     * @param {number} [entry.taskId] 任务 ID
     * @param {string} [entry.caseNo] 用例编号
     * @param {string} [entry.level] 日志级别
     * @param {string} entry.message 日志正文
     * @param {number} [entry.stepOrder] 步骤序号
     * @returns {Promise<void>} 完成信号
     */
    async function publish({
                               executionId,
                               taskId = null,
                               caseNo = null,
                               level = DEFAULT_LOG_LEVEL,
                               message,
                               stepOrder = null,
                           }) {
        if (!settings.publishEnabled || !executionId || !message) {
            return
        }
        const payload = {
            executionId,
            taskId,
            caseNo,
            seq: nextSeq(),
            time: formatLocalSecond(),
            level,
            message,
            stepOrder,
        }
        try {
            await publishTransient(settings.routingKey, payload)
        } catch (error) {
            log.warn('执行日志发布失败，已忽略', {
                executionId,
                level,
                reason: error.message,
            })
        }
    }

    return {publish}
}
