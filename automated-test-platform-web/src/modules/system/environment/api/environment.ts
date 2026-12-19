/**
 * 环境配置接口
 *
 * @Author ByDWL
 */
import {systemResource} from '../../shared/action'

const environmentResource = systemResource('environment')

// 分页查询环境
export function pageEnvironments(params: EnvironmentQuery): Promise<PageResult<EnvironmentItem>> {
    return environmentResource.page(params)
}

// 查询环境详情
export function getEnvironment(id: Id): Promise<EnvironmentItem> {
    return environmentResource.detail(id)
}

// 创建环境
export function createEnvironment(payload: EnvironmentCreatePayload): Promise<Id> {
    return environmentResource.create(payload)
}

// 更新环境
export function updateEnvironment(id: Id, payload: EnvironmentUpdatePayload): Promise<void> {
    return environmentResource.update(id, payload)
}

// 删除环境
export function deleteEnvironment(id: Id): Promise<void> {
    return environmentResource.remove(id)
}
