<template>
    <el-aside :width="isCollapse ? '64px' : '264px'">
        <el-menu
            :collapse="isCollapse"
            :collapse-transition="false"
            class="menu-style"
        >
            <div class="brand">
                <img :src="logoUrl" alt="logo" class="brand-logo" />
                <div v-show="!isCollapse" class="info-card">
                    <h1 class="brand-title">归物</h1>
                    <p class="brand-subtitle">管理后台</p>
                </div>
            </div>
            <el-menu-item
                v-for="item in backendChildren"
                :key="item.path"
                :index="item.path"
                @click="selectMenu(item)"
            >
                <el-icon><component :is="item.meta.icon" /></el-icon>
                <span>{{ item.meta.title }}</span>
            </el-menu-item>
        </el-menu>
    </el-aside>
</template>
<script setup>
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAdminStore } from '@/stores/admin'

const router = useRouter()
const route = useRoute()
const logoUrl = '/logo.svg'

const backendChildren = computed(() => router.options.routes[0].children)
const isCollapse = computed(() => useAdminStore().isCollapse)

const selectMenu = (item) => {
    router.push(`/back/${item.path}`)
}
</script>
<style lang="scss" scoped>
.menu-style {
    height: 100%;
    .brand {
        display: flex;
        align-items: center;
        justify-content: center;
        padding: 10px;
        background-color: #fff;
        border-bottom: 1px solid #e5e7eb;
        .brand-logo {
            width: 50px;
            height: 50px;
            margin-right: 10px;
        }
        .info-card {
            .brand-title {
                font-size: 20px;
                font-weight: bold;
                margin-bottom: 5px;
                color: #2f6f5e;
            }
            .brand-subtitle {
                font-size: 14px;
                color: #6b7280;
            }
        }
    }
}
</style>
