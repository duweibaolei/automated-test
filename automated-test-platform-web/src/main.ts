/**
 * 应用入口
 *
 * @Author ByDWL
 */
import App from './App.vue'
import router from './router'
import {ROUTE_PATHS, ROUTE_QUERY_KEYS} from '@/constants/route'
import 'ant-design-vue/dist/reset.css'
import './assets/styles/main.css'

const app = createApp(App)

app.use(createPinia())
app.use(router)

// 登录态失效时由路由层负责跳转
onSessionExpired(() => {
    const current = router.currentRoute.value
    if (current.path !== ROUTE_PATHS.LOGIN) {
        void router.replace({
            path: ROUTE_PATHS.LOGIN,
            query: {[ROUTE_QUERY_KEYS.REDIRECT]: current.fullPath},
        })
    }
})

app.mount('#app')
