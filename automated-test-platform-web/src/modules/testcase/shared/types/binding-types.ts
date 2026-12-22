/**
 * 用例绑定的标签、链路、元素与数据集类型。
 *
 * @Author ByDWL
 */
import type {EnableStatus, Id, ScopeType} from '@/types/common'
import type {CaseSource} from './common-types'

/** 定位类型 */
export type LocatorType = 'css' | 'xpath' | 'id' | 'data-testid' | 'name'

/** 节点类型（与影响范围类型同源） */
export type LinkNodeType = ScopeType

/** 用例已绑定标签（用例详情与列表） */
export interface CaseTagBrief {
    id: Id
    tagName: string
    tagColor: string
}

/** 用例已绑定链路（用例详情与列表） */
export interface CaseLinkBrief {
    id: Id
    linkNo: string
    linkName: string
}

/** 用例已绑定测试数据集（用例详情与列表） */
export interface CaseDataSetBrief {
    id: Id
    setName: string
}

/** 页面元素，对应 page_element 表 */
export interface PageElement {
    id: Id
    elementCode: string
    elementName: string
    pageName: string
    locatorType: LocatorType
    locatorValue: string
    backupLocatorType?: LocatorType
    backupLocatorValue?: string
    description?: string
    source: CaseSource
    status: EnableStatus
    createdAt?: string
    updatedAt?: string
}

/** 页面元素新增入参 */
export interface CreatePageElementPayload {
    elementCode: string
    elementName: string
    pageName: string
    locatorType: LocatorType
    locatorValue: string
    backupLocatorType?: LocatorType
    backupLocatorValue?: string
    description?: string
    source?: CaseSource
}

/** 页面元素更新入参（不允许修改元素编码） */
export interface UpdatePageElementPayload {
    elementName: string
    pageName: string
    locatorType: LocatorType
    locatorValue: string
    backupLocatorType?: LocatorType
    backupLocatorValue?: string
    description?: string
    status?: EnableStatus
}

/** 业务链路节点，对应 link_node 表 */
export interface LinkNode {
    id: Id
    linkId?: Id
    nodeOrder: number
    nodeType: LinkNodeType
    nodeName: string
    nodeIdentifier: string
    assertRule?: string
}

/** 业务链路，对应 business_link 表 */
export interface BusinessLink {
    id: Id
    linkNo: string
    linkName: string
    description?: string
    source: CaseSource
    status: EnableStatus
    version: number
    createdBy?: string
    updatedBy?: string
    updatedAt?: string
    caseCount?: number
    nodes?: LinkNode[]
}

/** 业务链路新增入参 */
export interface CreateBusinessLinkPayload {
    linkName: string
    description?: string
    source?: CaseSource
}

/** 业务链路更新入参（不含节点） */
export interface UpdateBusinessLinkPayload {
    linkName: string
    description?: string
    source?: CaseSource
    status?: EnableStatus
}

/** 用例标签，对应 case_tag 表 */
export interface CaseTag {
    id: Id
    tagName: string
    tagColor: string
    boundCaseCount?: number
    createdAt?: string
    updatedAt?: string
}

/** 用例标签新增入参 */
export interface CreateCaseTagPayload {
    tagName: string
    tagColor: string
}

/** 用例标签更新入参 */
export interface UpdateCaseTagPayload {
    tagName: string
    tagColor: string
}

/** 测试数据集，对应 test_data_set 表 */
export interface TestDataSet {
    id: Id
    setName: string
    description?: string
    dataJson: string
    content: Record<string, unknown>
    source: 'auto' | 'manual'
    createdBy: string
    createdAt?: string
    updatedAt: string
}

/** 测试数据集新增入参 */
export interface CreateTestDataSetPayload {
    setName: string
    description?: string
    dataJson: string
    source?: 'auto' | 'manual'
}

/** 测试数据集更新入参 */
export interface UpdateTestDataSetPayload {
    setName: string
    description?: string
    dataJson: string
    source?: 'auto' | 'manual'
}
