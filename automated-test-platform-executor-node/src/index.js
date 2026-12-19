/**
 * 执行节点进程入口
 * 仅负责判断直接运行、启动组装器和注册停机流程
 *
 * @Author ByDWL
 */

import {pathToFileURL} from 'node:url'

import {startNode} from './app/assembler.js'

export {startNode} from './app/assembler.js'

/**
 * 判断当前模块是否为直接执行入口
 *
 * @returns {boolean} 是否直接执行
 */
function isDirectRun() {
    const entry = process.argv[1]
    return Boolean(entry) && import.meta.url === pathToFileURL(entry).href
}

if (isDirectRun()) {
    startNode()
        .then(({shutdown}) => shutdown.register())
        .catch((error) => {
            console.error('执行节点启动失败', error)
            process.exit(1)
        })
}
