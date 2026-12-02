<template>
    <div class="frontend-layout">
        <div class="navbar-container">
            <div class="brand-section">
                <img :src="logoUrl" alt="归物" class="brand-logo" />
                <h1 class="brand-name">归物</h1>
            </div>
            <div class="nav-section">
                <router-link to="/" class="nav-link">首页</router-link>
                <router-link to="/publish" class="nav-link" v-if="isLoggedIn">发布信息</router-link>
                <router-link to="/my-items" class="nav-link" v-if="isLoggedIn">我的发布</router-link>
                <router-link to="/my-claims" class="nav-link" v-if="isLoggedIn">我的认领</router-link>
                <router-link to="/notifications" class="nav-link" v-if="isLoggedIn">
                    <el-badge :value="unread" :hidden="unread === 0" :max="99">消息</el-badge>
                </router-link>
                <router-link v-if="isAdmin" to="/back/dashboard" class="nav-link">管理后台</router-link>
                <el-button v-if="isLoggedIn" class="logout-btn" @click="handleLogout">退出登录</el-button>
                <template v-else>
                    <router-link to="/auth/login" class="nav-link">登录</router-link>
                    <router-link to="/auth/register" class="nav-link">
                        <el-button type="primary">注册</el-button>
                    </router-link>
                </template>
            </div>
        </div>
        <div class="main-content">
            <router-view></router-view>
        </div>
        <div class="footer-container">
            <div class="footer-bottom">
                <p>&copy; 2026 归物 · 校园失物招领. All rights reserved.</p>
            </div>
        </div>
    </div>
</template>
<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { logout } from '@/api/user'
import { getUnreadCount } from '@/api/notification'
import { useRouter } from 'vue-router'

const router = useRouter()
const logoUrl = '/logo.svg'
const isLoggedIn = ref(false)
const isAdmin = ref(false)
const unread = ref(0)

const loadUnread = async () => {
    if (!localStorage.getItem('token')) {
        unread.value = 0
        return
    }
    try {
        unread.value = await getUnreadCount()
    } catch (e) {
        unread.value = 0
    }
}

// 登出
const handleLogout = () => {
    logout().then(() => {
        localStorage.removeItem('token')
        localStorage.removeItem('userInfo')
        router.push('/auth/login')
    })
}

onMounted(() => {
    isLoggedIn.value = localStorage.getItem('token') !== null
    const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')
    isAdmin.value = userInfo.userType === 2
    loadUnread()
    window.addEventListener('guiwu:notification-changed', loadUnread)
})

onUnmounted(() => {
    window.removeEventListener('guiwu:notification-changed', loadUnread)
})
</script>
<style scoped lang="scss">
.frontend-layout {
    min-height: 100vh;
    display: flex;
    flex-direction: column;
    background-color: #fff;

    .navbar-container {
        max-width: 1200px;
        width: 100%;
        margin: 0 auto;
        padding: 10px;
        display: flex;
        align-items: center;
        justify-content: space-between;

        .brand-section {
            display: flex;
            align-items: center;

            .brand-logo {
                width: 44px;
                height: 44px;
            }

            .brand-name {
                margin-left: 10px;
                font-size: 24px;
                font-weight: 600;
                color: #2f6f5e;
            }
        }

        .nav-section {
            display: flex;
            align-items: center;
            gap: 28px;

            .nav-link {
                color: #4b5563;
                font-size: 16px;
                font-weight: 500;

                &:hover {
                    color: #2f6f5e;
                }
            }
        }
    }

    .main-content {
        flex: 1;
    }

    .footer-container {
        background: #1f2937;
        color: white;
        padding: 15px 0;
        margin-top: auto;

        .footer-bottom {
            max-width: 1200px;
            margin: 0 auto;
            padding: 0 10px;
            text-align: center;
        }
    }
}
</style>
