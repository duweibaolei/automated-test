/**
 * 环境变量接口
 *
 * @Author ByDWL
 */
import {systemResource} from '../../shared/action'

const envVariableResource = systemResource('envVariable')

// 分页查询环境变量
export function pageEnvVariables(params: EnvVariableQuery): Promise<PageResult<EnvironmentVariableItem>> {
    return envVariableResource.page(params)
}

// 创建环境变量
export function createEnvVariable(payload: EnvVariableCreatePayload): Promise<Id> {
    return envVariableResource.create(payload)
}

// 更新环境变量
export function updateEnvVariable(id: Id, payload: EnvVariableUpdatePayload): Promise<void> {
    return envVariableResource.update(id, payload)
}

// 删除环境变量
export function deleteEnvVariable(id: Id): Promise<void> {
    return envVariableResource.remove(id)
}
