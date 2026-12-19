/**
 * 通用资源增删改查客户端
 *
 * @Author ByDWL
 */
import {actionRequest} from '@/api/request'

// 通用资源客户端，操作类型固定为 list/create/update/delete
export interface CrudApi<T, C = unknown, U = C, Q = Record<string, never>> {
    list(query?: Q): Promise<T>

    create(data: C): Promise<Id>

    update(id: Id, data: U): Promise<void>

    delete(id: Id): Promise<void>
}

// 创建类型化资源客户端，不暴露任意资源或任意操作名
export function createCrudApi<T, C = unknown, U = C, Q = Record<string, never>>(resource: string): CrudApi<T, C, U, Q> {
    return {
        list(data?: Q) {
            return actionRequest<T>('crud.execute', {resource, operation: 'list', data})
        },
        create(data: C) {
            return actionRequest<Id>('crud.execute', {resource, operation: 'create', data})
        },
        update(id: Id, data: U) {
            return actionRequest<void>('crud.execute', {resource, operation: 'update', id, data})
        },
        delete(id: Id) {
            return actionRequest<void>('crud.execute', {resource, operation: 'delete', id})
        },
    }
}
