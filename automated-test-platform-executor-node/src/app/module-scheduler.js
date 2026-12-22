/**
 * 模块生命周期调度器
 * 按登记顺序启动模块，按逆序停止入口接收与释放资源，单个模块异常不阻断其余模块收尾
 *
 * @Author ByDWL
 */

import {toErrorText} from '../shared/error-message.js'

/**
 * 创建模块调度器
 *
 * @param {object} params 依赖
 * @param {object} params.log 日志器
 * @returns {object} 调度器
 */
export function createModuleScheduler({log}) {
    /** @type {Array<{name: string, start: Function|null, stopIntake: Function|null, stopFinalize: Function|null}>} */
    const modules = []
    /** @type {Map<string, string>} */
    const states = new Map()

    /**
     * 登记运行时模块
     *
     * @param {object} module 模块描述
     * @param {string} module.name 模块名
     * @param {Function|null} [module.start] 启动钩子
     * @param {Function|null} [module.stopIntake] 停止接收入口钩子
     * @param {Function|null} [module.stopFinalize] 释放资源钩子
     * @returns {object} 调度器本身，支持链式登记
     */
    function register(module) {
        if (!module?.name) {
            throw new Error('模块名不能为空')
        }
        if (modules.some((item) => item.name === module.name)) {
            throw new Error(`模块重复注册：${module.name}`)
        }
        modules.push({
            name: module.name,
            start: module.start ?? null,
            stopIntake: module.stopIntake ?? null,
            stopFinalize: module.stopFinalize ?? null,
        })
        states.set(module.name, 'registered')
        return api
    }

    /**
     * 按逆序执行指定钩子，单项失败只告警
     *
     * @param {string} hookName 钩子名称
     * @param {string} failMessage 失败日志正文
     * @returns {Promise<void>} 完成信号
     */
    async function runReverseHook(hookName, failMessage) {
        for (const entry of [...modules].reverse()) {
            const hook = entry[hookName]
            if (typeof hook !== 'function') {
                continue
            }
            try {
                await hook()
            } catch (error) {
                log.warn(failMessage, {
                    module: entry.name,
                    reason: toErrorText(error),
                })
            }
        }
    }

    /**
     * 按登记顺序启动全部模块，任一模块失败时回滚已启动模块
     *
     * @returns {Promise<void>} 完成信号
     */
    async function startAll() {
        let current = null
        try {
            for (const entry of modules) {
                current = entry
                if (typeof entry.start === 'function') {
                    await entry.start()
                }
                states.set(entry.name, 'started')
                log.debug('模块已启动', {module: entry.name})
            }
        } catch (error) {
            log.error('模块启动失败，回滚已启动模块', {
                module: current?.name ?? null,
                reason: toErrorText(error),
            })
            await stopIntakeAll()
            await finalizeAll()
            throw error
        }
    }

    /**
     * 逆序停止入口接收
     *
     * @returns {Promise<void>} 完成信号
     */
    async function stopIntakeAll() {
        await runReverseHook('stopIntake', '停止模块入口失败')
        for (const [name, state] of states) {
            if (state === 'started') {
                states.set(name, 'intake-stopped')
            }
        }
    }

    /**
     * 逆序释放模块资源
     *
     * @returns {Promise<void>} 完成信号
     */
    async function finalizeAll() {
        await runReverseHook('stopFinalize', '释放模块资源失败')
        for (const name of states.keys()) {
            states.set(name, 'stopped')
        }
    }

    /**
     * 读取已登记模块与状态快照
     *
     * @returns {Array<{name: string, state: string}>} 模块列表
     */
    function list() {
        return modules.map((entry) => ({
            name: entry.name,
            state: states.get(entry.name) ?? 'registered',
        }))
    }

    const api = {
        register,
        startAll,
        stopIntakeAll,
        finalizeAll,
        list,
        get size() {
            return modules.length
        },
    }
    return api
}
