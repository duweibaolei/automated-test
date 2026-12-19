/**
 * 执行产物上传器测试
 * 覆盖上传开关、成功响应、失败降级和空内容跳过
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'

import {createArtifactUploader} from '../../../src/modules/execution/result/artifact-uploader.js'

/**
 * 构造静默日志器
 *
 * @returns {object} 日志器
 */
function silentLogger() {
    const entries = []
    return {
        entries,
        info: (...args) => entries.push(['info', ...args]),
        warn: (...args) => entries.push(['warn', ...args]),
        error: (...args) => entries.push(['error', ...args]),
        debug: () => {
        },
    }
}

const BASE_CONFIG = {
    artifact: {
        enabled: true,
        baseUrl: 'http://127.0.0.1:8080/',
        nodeToken: 'token-1',
        timeoutMs: 1000,
    },
}

test('禁用产物上传时不发起请求', async () => {
    const log = silentLogger()
    const uploader = createArtifactUploader({
        config: {artifact: {...BASE_CONFIG.artifact, enabled: false}},
        log,
    })
    const originalFetch = globalThis.fetch
    let called = 0
    globalThis.fetch = async () => {
        called += 1
        return {ok: true, json: async () => ({data: {url: '/x.png'}})}
    }
    try {
        const url = await uploader.upload({
            executionId: 1,
            kind: 'screenshot',
            buffer: Buffer.from('png'),
            fileName: 'screenshot.png',
        })
        assert.equal(url, null)
        assert.equal(called, 0)
    } finally {
        globalThis.fetch = originalFetch
    }
})

test('上传成功时返回后端给出的地址', async () => {
    const log = silentLogger()
    const uploader = createArtifactUploader({config: BASE_CONFIG, log})
    const originalFetch = globalThis.fetch
    let received = null
    globalThis.fetch = async (url, init) => {
        received = {url, init}
        return {
            ok: true,
            json: async () => ({
                code: 200,
                data: {url: '/api/open-actions?action=executionArtifact.download&storageKey=x.png'},
            }),
        }
    }
    try {
        const url = await uploader.upload({
            executionId: 9,
            kind: 'screenshot',
            buffer: Buffer.from('png'),
            fileName: 'screenshot.png',
        })
        assert.equal(url, '/api/open-actions?action=executionArtifact.download&storageKey=x.png')
        assert.equal(
            received.url,
            'http://127.0.0.1:8080/api/open-actions',
        )
        assert.equal(received.init.headers['X-Exec-Node-Token'], 'token-1')
    } finally {
        globalThis.fetch = originalFetch
    }
})

test('上传失败时返回 null 且只记告警', async () => {
    const log = silentLogger()
    const uploader = createArtifactUploader({config: BASE_CONFIG, log})
    const originalFetch = globalThis.fetch
    globalThis.fetch = async () => ({
        ok: false,
        status: 500,
        json: async () => ({code: 500, message: 'boom'}),
    })
    try {
        const url = await uploader.upload({
            executionId: 9,
            kind: 'screenshot',
            buffer: Buffer.from('png'),
            fileName: 'screenshot.png',
        })
        assert.equal(url, null)
        assert.equal(
            log.entries.filter(([level]) => level === 'warn').length,
            1,
        )
    } finally {
        globalThis.fetch = originalFetch
    }
})

test('录像上传成功后删除本地文件', async () => {
    const log = silentLogger()
    const uploader = createArtifactUploader({config: BASE_CONFIG, log})
    const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'atp-video-test-'))
    const videoPath = path.join(directory, 'run.webm')
    fs.writeFileSync(videoPath, 'video-bytes')
    const originalFetch = globalThis.fetch
    globalThis.fetch = async () => ({
        ok: true,
        json: async () => ({code: 200, data: {url: '/video.webm'}}),
    })
    try {
        const url = await uploader.upload({
            executionId: 12,
            kind: 'video',
            filePath: videoPath,
        })
        assert.equal(url, '/video.webm')
        assert.equal(fs.existsSync(videoPath), false, '上传成功后应删除本地录像')
    } finally {
        globalThis.fetch = originalFetch
        fs.rmSync(directory, {recursive: true, force: true})
    }
})

test('录像上传失败时保留本地文件并告警', async () => {
    const log = silentLogger()
    const uploader = createArtifactUploader({config: BASE_CONFIG, log})
    const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'atp-video-test-'))
    const videoPath = path.join(directory, 'run.webm')
    fs.writeFileSync(videoPath, 'video-bytes')
    const originalFetch = globalThis.fetch
    globalThis.fetch = async () => ({
        ok: false,
        status: 500,
        json: async () => ({code: 500, message: 'boom'}),
    })
    try {
        const url = await uploader.upload({
            executionId: 12,
            kind: 'video',
            filePath: videoPath,
        })
        assert.equal(url, null)
        assert.equal(fs.existsSync(videoPath), true, '上传失败应保留本地录像待清理')
        assert.ok(
            log.entries.some(
                ([level, message]) =>
                    level === 'warn' && message.includes('上传失败'),
            ),
        )
    } finally {
        globalThis.fetch = originalFetch
        fs.rmSync(directory, {recursive: true, force: true})
    }
})

test('无内容时直接跳过上传', async () => {
    const log = silentLogger()
    const uploader = createArtifactUploader({config: BASE_CONFIG, log})
    const originalFetch = globalThis.fetch
    let called = 0
    globalThis.fetch = async () => {
        called += 1
        return {ok: true, json: async () => ({data: {url: '/x.png'}})}
    }
    try {
        const url = await uploader.upload({
            executionId: 9,
            kind: 'screenshot',
            buffer: Buffer.alloc(0),
            fileName: 'screenshot.png',
        })
        assert.equal(url, null)
        assert.equal(called, 0)
    } finally {
        globalThis.fetch = originalFetch
    }
})
