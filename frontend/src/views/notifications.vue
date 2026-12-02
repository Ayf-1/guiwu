<template>
    <div class="notifications">
        <div class="page-head">
            <div>
                <h2>消息中心</h2>
                <p>匹配与认领相关的通知都在这里。</p>
            </div>
            <el-button :disabled="unread === 0" @click="handleReadAll">全部已读</el-button>
        </div>

        <el-card shadow="never">
            <div v-loading="loading">
                <div v-if="records.length" class="list">
                    <div
                        v-for="notice in records"
                        :key="notice.id"
                        class="item"
                        :class="{ unread: notice.isRead === 0 }"
                        @click="openNotification(notice)"
                    >
                        <span v-if="notice.isRead === 0" class="dot"></span>
                        <div class="body">
                            <div class="title">{{ notice.title }}</div>
                            <div class="content">{{ notice.content }}</div>
                            <div class="time">{{ formatDateTime(notice.createdAt) }}</div>
                        </div>
                        <el-icon><ArrowRight /></el-icon>
                    </div>
                </div>
                <el-empty v-else description="暂时没有消息" />
            </div>

            <div v-if="total > query.size" class="pagination">
                <el-pagination
                    v-model:current-page="query.current"
                    background
                    layout="prev, pager, next"
                    :page-size="query.size"
                    :total="total"
                    @current-change="fetchList"
                />
            </div>
        </el-card>
    </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
    getUnreadCount,
    markAllRead,
    markRead,
    notificationPage
} from '@/api/notification'
import { formatDateTime } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const records = ref([])
const total = ref(0)
const unread = ref(0)
const query = reactive({ current: 1, size: 10 })

const notifyChanged = () => {
    window.dispatchEvent(new Event('guiwu:notification-changed'))
}

const fetchUnread = async () => {
    try {
        unread.value = await getUnreadCount()
    } catch (e) {
        unread.value = 0
    }
}

const fetchList = async () => {
    loading.value = true
    try {
        const data = await notificationPage(query)
        records.value = data.records || []
        total.value = data.total || 0
        await fetchUnread()
    } finally {
        loading.value = false
    }
}

const openNotification = async (notice) => {
    if (notice.isRead === 0) {
        try {
            await markRead(notice.id)
            notice.isRead = 1
            unread.value = Math.max(0, unread.value - 1)
            notifyChanged()
        } catch (e) {
            // 标记失败不阻止跳转
        }
    }
    if (notice.relatedId) {
        router.push(`/item/${notice.relatedId}`)
    }
}

const handleReadAll = async () => {
    await markAllRead()
    records.value.forEach((notice) => {
        notice.isRead = 1
    })
    unread.value = 0
    notifyChanged()
    ElMessage.success('已全部标记为已读')
}

onMounted(fetchList)
</script>
<style scoped lang="scss">
.notifications {
    max-width: 900px;
    margin: 0 auto;
    padding: 30px 20px 50px;

    .page-head {
        display: flex;
        align-items: flex-start;
        justify-content: space-between;
        margin-bottom: 18px;

        h2 {
            font-size: 26px;
            color: #1f2937;
            margin-bottom: 8px;
        }

        p {
            color: #6b7280;
        }
    }

    .list {
        display: flex;
        flex-direction: column;
    }

    .item {
        display: flex;
        align-items: center;
        gap: 12px;
        padding: 16px 12px;
        border-bottom: 1px solid #f1f5f9;
        cursor: pointer;

        &:last-child {
            border-bottom: none;
        }

        &:hover {
            background: #f8fbfa;
        }

        &.unread .title {
            color: #1f2937;
            font-weight: 600;
        }

        .dot {
            width: 8px;
            height: 8px;
            border-radius: 50%;
            background: #ef4444;
            flex-shrink: 0;
        }

        .body {
            flex: 1;

            .title {
                color: #4b5563;
                margin-bottom: 6px;
            }

            .content {
                font-size: 13px;
                color: #6b7280;
                margin-bottom: 6px;
            }

            .time {
                font-size: 12px;
                color: #9ca3af;
            }
        }

        .el-icon {
            color: #9ca3af;
        }
    }

    .pagination {
        margin-top: 20px;
        display: flex;
        justify-content: flex-end;
    }
}
</style>
