/**
 * 任务接口请求载荷测试
 *
 * @Author ByDWL
 */
import {beforeEach, describe, expect, it, vi} from 'vitest'
import {createTask, updateTestTask} from './api'
import type {TaskFormState} from './types'

const {actionRequestMock} = vi.hoisted(() => ({
    actionRequestMock: vi.fn(),
}))

vi.mock('@/api/request', () => ({
    actionRequest: actionRequestMock,
}))

/**
 * 构造最小任务表单
 *
 * @param envId 执行环境 ID
 * @returns 任务表单
 */
function buildForm(envId?: Id): TaskFormState {
    return {
        taskName: '登录回归',
        caseScope: 'case_set',
        caseIds: ['1001'],
        envId,
        browserType: 'chromium',
        concurrency: 1,
        retryTimes: 0,
        scheduled: false,
    }
}

describe('任务接口请求载荷', () => {
    beforeEach(() => {
        actionRequestMock.mockReset()
    })

    it('创建任务时将空环境 ID 归一为未传', async () => {
        await createTask(buildForm(''))

        const [, payload] = actionRequestMock.mock.calls[0]
        expect(payload.envId).toBeUndefined()
        expect(JSON.parse(JSON.stringify(payload))).not.toHaveProperty('envId')
    })

    it('更新任务时保留有效环境 ID', async () => {
        await updateTestTask('2001', {envId: '1001', taskName: '更新后的任务'})

        const [action, payload] = actionRequestMock.mock.calls[0]
        expect(action).toBe('testTask.updateTask')
        expect(payload.id).toBe('2001')
        expect(payload.envId).toBe('1001')
    })
})
