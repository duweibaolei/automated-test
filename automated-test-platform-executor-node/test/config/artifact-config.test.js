/**
 * 执行产物配置测试
 * 覆盖节点上传令牌的必填校验：缺失、空白与历史公开默认值都必须让节点启动失败
 *
 * @Author ByDWL
 */

import assert from 'node:assert/strict'
import {describe, it} from 'node:test'

import {loadArtifactConfig} from '../../src/config/sections/execution/artifact-config.js'

describe('执行产物配置', () => {
    it('缺少节点上传令牌时启动失败', () => {
        assert.throws(() => loadArtifactConfig({}), /EXEC_NODE_TOKEN/)
    })

    it('节点上传令牌为空白时启动失败', () => {
        assert.throws(() => loadArtifactConfig({EXEC_NODE_TOKEN: '   '}), /EXEC_NODE_TOKEN/)
    })

    it('沿用公开默认令牌时启动失败', () => {
        assert.throws(() => loadArtifactConfig({EXEC_NODE_TOKEN: 'atp-exec-node-dev'}), /公开默认值/)
    })

    it('注入独立令牌时返回该令牌', () => {
        const config = loadArtifactConfig({EXEC_NODE_TOKEN: 'node-token-from-env'})
        assert.equal(config.artifact.nodeToken, 'node-token-from-env')
    })
})
