/**
 * 请求层统一响应与登录态处理测试
 *
 * @Author ByDWL
 */
import {afterEach, beforeEach, describe, expect, it, vi} from 'vitest'
import {message} from 'ant-design-vue'
import type {AxiosRequestConfig, AxiosResponse, InternalAxiosRequestConfig} from 'axios'
import axios from 'axios'
import {actionDownload, actionRequest, ApiError, http, onSessionExpired} from './request'

const originalAdapter = http.defaults.adapter

let errorSpy: ReturnType<typeof vi.spyOn>

// 用固定响应替换默认适配器，模拟后端返回
function mockAdapter(build: (config: InternalAxiosRequestConfig) => AxiosResponse): void {
    http.defaults.adapter = async (config: AxiosRequestConfig) => build(config as InternalAxiosRequestConfig)
}

// 刷新与重放阶段的失败响应
function httpError(config: AxiosRequestConfig, status: number, text: string): never {
    throw {
        config,
        isAxiosError: true,
        message: text,
        response: {status, statusText: text, headers: {}, data: {code: status, message: text}, config},
    }
}

// 构造 Blob 响应体
function blobResponse(config: AxiosRequestConfig, blob: Blob, headers: Record<string, string>): AxiosResponse {
    return {
        data: blob,
        status: 200,
        statusText: 'OK',
        headers,
        config: config as InternalAxiosRequestConfig,
    }
}

describe('actionDownload 响应处理', () => {
    beforeEach(() => {
        errorSpy = vi.spyOn(message, 'error').mockImplementation(() => ({}) as ReturnType<typeof message.error>)
    })

    afterEach(() => {
        errorSpy.mockRestore()
        http.defaults.adapter = originalAdapter
    })

    it('下载响应为 JSON 错误体时按业务错误处理且不产生文件', async () => {
        const failure = {code: 4004, message: '报告不存在', data: null, timestamp: 0}
        mockAdapter((config) =>
            blobResponse(config, new Blob([JSON.stringify(failure)], {type: 'application/json'}), {
                'content-type': 'application/json',
            }),
        )

        const error = await actionDownload('testReport.export', {id: '1'}).catch((reason: unknown) => reason)

        expect(error).toBeInstanceOf(ApiError)
        expect((error as ApiError).code).toBe(4004)
        expect(errorSpy).toHaveBeenCalledWith('报告不存在')
    })

    it('下载响应为二进制文件时正常返回 Blob', async () => {
        mockAdapter((config) =>
            blobResponse(config, new Blob(['编号,名称'], {type: 'text/csv'}), {
                'content-type': 'text/csv',
                'content-disposition': 'attachment; filename="report.csv"',
            }),
        )

        const response = await actionDownload('testReport.export', {id: '1', format: 'csv'})

        expect(response.data).toBeInstanceOf(Blob)
        expect(errorSpy).not.toHaveBeenCalled()
    })
})

describe('retryWithNewToken 登录态清理', () => {
    const sessionExpired = vi.fn()
    let postSpy: ReturnType<typeof vi.spyOn>

    beforeEach(() => {
        errorSpy = vi.spyOn(message, 'error').mockImplementation(() => ({}) as ReturnType<typeof message.error>)
        localStorage.clear()
        localStorage.setItem(TOKEN_STORAGE_KEY, 'old-token')
        postSpy = vi.spyOn(axios, 'post')
        sessionExpired.mockReset()
        onSessionExpired(sessionExpired)
    })

    afterEach(() => {
        postSpy.mockRestore()
        errorSpy.mockRestore()
        http.defaults.adapter = originalAdapter
        localStorage.clear()
    })

    it('刷新接口网络错误时保持登录态', async () => {
        postSpy.mockRejectedValueOnce(Object.assign(new Error('Network Error'), {isAxiosError: true}))
        http.defaults.adapter = async (config: AxiosRequestConfig) => httpError(config, 401, '未认证')

        await expect(actionRequest('demo.action')).rejects.toBeTruthy()

        expect(sessionExpired).not.toHaveBeenCalled()
        expect(localStorage.getItem(TOKEN_STORAGE_KEY)).toBe('old-token')
    })

    it('刷新接口返回 401 时清理登录态', async () => {
        postSpy.mockRejectedValueOnce({
            isAxiosError: true,
            message: 'Request failed with status code 401',
            response: {status: 401, statusText: 'Unauthorized', headers: {}, data: {code: 401, message: '令牌已失效'}},
        })
        http.defaults.adapter = async (config: AxiosRequestConfig) => httpError(config, 401, '未认证')

        await expect(actionRequest('demo.action')).rejects.toBeTruthy()

        expect(sessionExpired).toHaveBeenCalledTimes(1)
        expect(localStorage.getItem(TOKEN_STORAGE_KEY)).toBeNull()
    })

    it('刷新接口返回认证业务码时清理登录态', async () => {
        postSpy.mockResolvedValueOnce({data: {code: 1005, message: '令牌已失效', data: null}})
        http.defaults.adapter = async (config: AxiosRequestConfig) => httpError(config, 401, '未认证')

        await expect(actionRequest('demo.action')).rejects.toBeTruthy()

        expect(sessionExpired).toHaveBeenCalledTimes(1)
    })

    it('刷新成功后重放遇到服务端 5xx 时保持登录态', async () => {
        postSpy.mockResolvedValueOnce({data: {code: 200, message: '成功', data: {token: 'new-token'}}})
        let requestTimes = 0
        http.defaults.adapter = async (config: AxiosRequestConfig) => {
            requestTimes += 1
            if (requestTimes === 1) {
                httpError(config, 401, '未认证')
            }
            httpError(config, 500, '服务器内部错误')
        }

        await expect(actionRequest('demo.action')).rejects.toBeTruthy()

        expect(requestTimes).toBe(2)
        expect(sessionExpired).not.toHaveBeenCalled()
        expect(localStorage.getItem(TOKEN_STORAGE_KEY)).toBe('new-token')
    })
})
