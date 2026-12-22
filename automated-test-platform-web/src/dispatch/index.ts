/**
 * 业务模块统一调度入口
 * 职责：汇集全部业务域模块清单并注册到调度器，供路由与侧边菜单统一编排
 *
 * @Author ByDWL
 */
import {ModuleDispatcher} from './ModuleDispatcher'
import {authModule} from '@/modules/auth/module'
import {dashboardModule} from '@/modules/dashboard/module'
import {analysisModule} from '@/modules/analysis/module'
import {testcaseModule} from '@/modules/testcase/module'
import {taskModule} from '@/modules/task/module'
import {reportModule} from '@/modules/report/module'
import {agentModule} from '@/modules/agent/module'
import {systemModule} from '@/modules/system/module'

export {ModuleDispatcher}

// 业务模块按注册顺序参与路由与菜单编排
export const moduleDispatcher = new ModuleDispatcher().registerAll([
    authModule,
    dashboardModule,
    analysisModule,
    testcaseModule,
    taskModule,
    reportModule,
    agentModule,
    systemModule,
])
