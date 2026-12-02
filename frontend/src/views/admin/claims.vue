<template>
    <div class="admin-claims">
        <div class="page-head">
            <div>
                <h2>认领管理</h2>
                <p>查看全站认领单与处理状态。</p>
            </div>
        </div>

        <el-card shadow="never">
            <el-form :inline="true" class="filters">
                <el-form-item label="状态">
                    <el-select v-model="query.status" clearable placeholder="全部状态" style="width: 150px">
                        <el-option
                            v-for="(label, value) in CLAIM_STATUS_LABEL"
                            :key="value"
                            :label="label"
                            :value="value"
                        />
                    </el-select>
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" @click="handleSearch">查询</el-button>
                    <el-button @click="handleReset">重置</el-button>
                </el-form-item>
            </el-form>

            <el-table v-loading="loading" :data="records">
                <el-table-column label="物品" min-width="220">
                    <template #default="{ row }">
                        <div class="item-cell" @click="$router.push(`/item/${row.itemId}`)">
                            <el-tag size="small" :type="TYPE_TAG[row.itemType]">
                                {{ TYPE_LABEL[row.itemType] }}
                            </el-tag>
                            <span class="item-title">{{ row.itemTitle }}</span>
                        </div>
                    </template>
                </el-table-column>
                <el-table-column prop="applicantName" label="申请人" width="120" />
                <el-table-column prop="ownerName" label="发布人" width="120" />
                <el-table-column prop="message" label="认领说明" min-width="200" show-overflow-tooltip>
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
import { adminClaimPage } from '@/api/admin'
import { formatDateTime } from '@/utils/format'
import { TYPE_LABEL, TYPE_TAG } from '@/config/item'
import { CLAIM_STATUS_LABEL, CLAIM_STATUS_TAG } from '@/config/claim'

const loading = ref(false)
const records = ref([])
const total = ref(0)

const query = reactive({
    current: 1,
    size: 10,
    status: ''
})

const fetchList = async () => {
    loading.value = true
    try {
        const data = await adminClaimPage(query)
        records.value = data.records || []
        total.value = data.total || 0
    } finally {
        loading.value = false
    }
}

const handleSearch = () => {
    query.current = 1
    fetchList()
}

const handleReset = () => {
    query.status = ''
    query.current = 1
    fetchList()
}

onMounted(fetchList)
</script>
<style scoped lang="scss">
.admin-claims {
    .page-head {
        margin-bottom: 18px;

        h2 {
            font-size: 24px;
            color: #1f2937;
            margin-bottom: 6px;
        }

        p {
            color: #6b7280;
            font-size: 14px;
        }
    }

    .filters {
        margin-bottom: 8px;
    }

    .item-cell {
        display: flex;
        align-items: center;
        gap: 8px;
        cursor: pointer;

        .item-title {
            color: #1f2937;
            font-weight: 500;
        }
    }

    .pagination {
        margin-top: 20px;
        display: flex;
        justify-content: flex-end;
    }
}
</style>
