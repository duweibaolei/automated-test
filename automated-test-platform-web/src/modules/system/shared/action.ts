/**
 * 系统管理动作客户端
 * 统一访问 system.query 与 system.command，按 resource 区分业务资源
 *
 * @Author ByDWL
 */

// 系统管理动作载荷，字段与后端 SystemActionRequest 对应
export interface SystemActionPayload {
    resource: string
    operation: string
    id?: Id
    dataId?: Id
    data?: unknown
}

// 执行指定资源的查询动作
export function systemQuery<T>(resource: string, operation: string, data?: unknown, id?: Id): Promise<T> {
    return actionRequest<T>('system.query', {resource, operation, id, data})
}

// 执行指定资源的写操作动作
export function systemCommand<T = void>(
    resource: string,
    operation: string,
    options: { id?: Id; dataId?: Id; data?: unknown } = {},
): Promise<T> {
    return actionRequest<T>('system.command', {
        resource,
        operation,
        id: options.id,
        dataId: options.dataId,
        data: options.data,
    })
}

// 创建资源专属客户端，消除各 API 文件重复传入资源名
export function systemResource(resource: string) {
    return {
        query<T>(operation: string, data?: unknown, id?: Id): Promise<T> {
            return systemQuery<T>(resource, operation, data, id)
        },
        command<T = void>(operation: string, options: { id?: Id; dataId?: Id; data?: unknown } = {}): Promise<T> {
            return systemCommand<T>(resource, operation, options)
        },
        page<T>(params: unknown): Promise<T> {
            return systemQuery<T>(resource, 'page', params)
        },
        detail<T>(id: Id): Promise<T> {
            return systemQuery<T>(resource, 'detail', undefined, id)
        },
        create<IdType = Id>(data: unknown): Promise<IdType> {
            return systemCommand<IdType>(resource, 'create', {data})
        },
        update(id: Id, data: unknown): Promise<void> {
            return systemCommand(resource, 'update', {id, data})
        },
        remove(id: Id): Promise<void> {
            return systemCommand(resource, 'delete', {id})
        },
    }
}
