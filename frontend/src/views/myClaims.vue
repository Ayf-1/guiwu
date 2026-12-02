<template>
    <div class="my-claims">
        <div class="page-head">
            <div>
                <h2>我的认领</h2>
                <p>发起和收到的认领申请都在这里处理。</p>
            </div>
        </div>

        <el-card shadow="never">
            <el-tabs v-model="activeTab" @tab-change="handleTabChange">
                <el-tab-pane label="我发起的" name="sent" />
                <el-tab-pane label="我收到的" name="received" />
            </el-tabs>

            <el-table v-loading="loading" :data="records">
                <el-table-column label="物品" min-width="220">
                    <template #default="{ row }">
                        <div class="item-cell" @click="$router.push(`/item/${row.itemId}`)">
                            <div class="thumb">
                                <img v-if="row.itemCoverUrl" :src="row.itemCoverUrl" :alt="row.itemTitle" />
                                <el-icon v-else><Picture /></el-icon>
                            </div>
                            <div class="item-text">
                                <div class="item-title">{{ row.itemTitle }}</div>
                                <el-tag size="small" :type="TYPE_TAG[row.itemType]">
                                    {{ TYPE_LABEL[row.itemType] }}
                                </el-tag>
                            </div>
                        </div>
                    </template>
                </el-table-column>
                <el-table-column label="对方" width="120">
                    <template #default="{ row }">
                        {{ activeTab === 'sent' ? row.ownerName : row.applicantName }}
                    </template>
                </el-table-column>
                <el-table-column prop="message" label="认领说明" min-width="180" show-overflow-tooltip>
                    <template #default="{ row }">{{ row.message || '-' }}</template>
                </el-table-column>
                <el-table-column label="状态" width="100">
                    <template #default="{ row }">
                        <el-tag :type="CLAIM_STATUS_TAG[row.status]">
                            {{ CLAIM_STATUS_LABEL[row.status] }}
                        </el-tag>
                    </template>
                </el-table-column>
                <el-table-column label="联系方式" width="140">
                    <template #default="{ row }">{{ row.contact || '-' }}</template>
                </el-table-column>
                <el-table-column label="申请时间" width="160">
                    <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
                </el-table-column>
                <el-table-column label="操作" width="170" fixed="right">
                    <template #default="{ row }">
                        <template v-if="row.viewerRole === 'OWNER' && row.status === 'PENDING'">
                            <el-button link type="success" @click="handleApprove(row)">同意</el-button>
                            <el-button link type="danger" @click="handleReject(row)">拒绝</el-button>
                        </template>
                        <el-button
                            v-else-if="row.viewerRole === 'OWNER' && row.status === 'APPROVED'"
                            link
                            type="primary"
                            @click="handleComplete(row)"
                        >
                            标记完成
                        </el-button>
                        <span v-else class="muted">-</span>
                    </template>
                </el-table-column>
            </el-table>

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
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
    approveClaim,
    completeClaim,
    myClaims,
    receivedClaims,
    rejectClaim
} from '@/api/claim'
import { formatDateTime } from '@/utils/format'
import { TYPE_LABEL, TYPE_TAG } from '@/config/item'
import { CLAIM_STATUS_LABEL, CLAIM_STATUS_TAG } from '@/config/claim'

const route = useRoute()
const activeTab = ref(route.query.tab === 'received' ? 'received' : 'sent')
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ current: 1, size: 10 })

const fetchList = async () => {
    loading.value = true
    try {
        const api = activeTab.value === 'received' ? receivedClaims : myClaims
        const data = await api(query)
        records.value = data.records || []
        total.value = data.total || 0
    } finally {
        loading.value = false
    }
}

const handleTabChange = () => {
    query.current = 1
    fetchList()
}

const handleApprove = (row) => {
    ElMessageBox.confirm(
        '同意后物品将进入“认领中”状态，其他同学不能再申请。确定同意吗？',
        '提示',
        { confirmButtonText: '确定同意', cancelButtonText: '取消', type: 'warning' }
    ).then(async () => {
        await approveClaim(row.id)
        ElMessage.success('已同意认领')
        fetchList()
    }).catch(() => {
        // 用户取消
    })
}

const handleReject = (row) => {
    ElMessageBox.confirm(
        '拒绝后本次认领将关闭，对方可以重新申请。确定拒绝吗？',
        '提示',
        { confirmButtonText: '确定拒绝', cancelButtonText: '取消', type: 'warning' }
    ).then(async () => {
        await rejectClaim(row.id)
        ElMessage.success('已拒绝认领')
        fetchList()
    }).catch(() => {
        // 用户取消
    })
}

const handleComplete = (row) => {
    ElMessageBox.confirm(
        '确认物品已经归还？完成后双方物品都会标记为已完成。',
        '提示',
        { confirmButtonText: '确定完成', cancelButtonText: '取消', type: 'warning' }
    ).then(async () => {
        await completeClaim(row.id)
        ElMessage.success('认领已完成')
        fetchList()
    }).catch(() => {
        // 用户取消
    })
}

onMounted(fetchList)
</script>
<style scoped lang="scss">
.my-claims {
    max-width: 1200px;
    margin: 0 auto;
    padding: 30px 20px 50px;

    .page-head {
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

    .item-cell {
        display: flex;
        align-items: center;
        gap: 10px;
        cursor: pointer;

        .thumb {
            width: 44px;
            height: 44px;
            border-radius: 6px;
            background: #f3f4f6;
            overflow: hidden;
            display: flex;
            align-items: center;
            justify-content: center;
            color: #9ca3af;
            flex-shrink: 0;

            img {
                width: 100%;
                height: 100%;
                object-fit: cover;
            }
        }

        .item-title {
            margin-bottom: 4px;
            color: #1f2937;
            font-weight: 500;
        }
    }

    .muted {
        color: #9ca3af;
    }

    .pagination {
        margin-top: 20px;
        display: flex;
        justify-content: flex-end;
    }
}
</style>
