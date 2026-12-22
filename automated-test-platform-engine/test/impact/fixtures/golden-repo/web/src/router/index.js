import {createRouter, createWebHistory} from 'vue-router'
import Login from '../pages/Login.vue'

const routes = [
    {
        path: '/login',
        name: 'Login',
        component: Login
    },
    {
        path: '/home',
        name: 'Home',
        component: () => import('../pages/Home.vue'),
        children: [
            {
                path: 'user-view',
                name: 'UserView',
                component: () => import('../pages/UserView.vue')
            }
        ]
    }
]

const router = createRouter({
    history: createWebHistory(),
    routes
})

export default router
