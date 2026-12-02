import { createRouter, createWebHistory } from 'vue-router'
import BackendLayout from '@/components/BackendLayout.vue'
import AuthLayout from '@/components/AuthLayout.vue'
import FrontendLayout from '@/components/FrontendLayout.vue'

// 管理端路由
const backendRoutes = [
    {
        path: '/back',
        redirect: '/back/dashboard',
        component: BackendLayout,
        children: [
            {
                path: 'dashboard',
                component: () => import('@/views/admin/dashboard.vue'),
                meta: { title: '数据看板', icon: 'PieChart' }
            },
            {
                path: 'items',
                component: () => import('@/views/admin/items.vue'),
                meta: { title: '物品管理', icon: 'Box' }
            },
            {
                path: 'claims',
                component: () => import('@/views/admin/claims.vue'),
                meta: { title: '认领管理', icon: 'Tickets' }
            }
        ]
    },
    {
        path: '/auth',
        component: AuthLayout,
        children: [
            {
                path: 'login',
                component: () => import('@/views/login.vue'),
                meta: { title: '登录' }
            },
            {
                path: 'register',
                component: () => import('@/views/register.vue'),
                meta: { title: '注册' }
            }
        ]
    }
]

// 用户端路由
const frontendRoutes = [
    {
        path: '/',
        component: FrontendLayout,
        children: [
            {
                path: '',
                component: () => import('@/views/home.vue')
            },
            {
                path: 'publish',
                component: () => import('@/views/itemPublish.vue')
            },
            {
                path: 'item/:id',
                component: () => import('@/views/itemDetail.vue'),
                props: true
            },
            {
                path: 'my-items',
                component: () => import('@/views/myItems.vue')
            },
            {
                path: 'my-claims',
                component: () => import('@/views/myClaims.vue')
            },
            {
                path: 'notifications',
                component: () => import('@/views/notifications.vue')
            }
        ]
    }
]

const router = createRouter({
    history: createWebHistory(),
    routes: [...backendRoutes, ...frontendRoutes]
})

// 需要登录才能访问的前台页面
const AUTH_PATHS = ['/publish', '/my-items', '/my-claims', '/notifications']

// 路由前置守卫
router.beforeEach((to, from, next) => {
    const token = localStorage.getItem('token')
    if (!token) {
        // 未登录只能浏览前台公开页面，后台和需要登录的页面跳登录
        if (to.path.startsWith('/back') || AUTH_PATHS.includes(to.path)) {
            next('/auth/login')
        } else {
            next()
        }
        return
    }

    const userInfoStr = localStorage.getItem('userInfo')
    const userInfo = userInfoStr ? JSON.parse(userInfoStr) : null

    if (userInfo && userInfo.userType === 2) {
        // 管理员可以访问后台，也可以到前台浏览和处理认领
        if (to.path.startsWith('/auth')) {
            next('/back/dashboard')
        } else {
            next()
        }
    } else if (userInfo && userInfo.userType === 1) {
        // 普通用户不能进入后台和登录页
        if (to.path.startsWith('/back') || to.path.startsWith('/auth')) {
            next('/')
        } else {
            next()
        }
    } else {
        next()
    }
})

export default router
