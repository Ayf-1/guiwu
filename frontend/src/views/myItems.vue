<template>
    <div class="my-items">
        <div class="page-head">
            <div>
                <h2>我的发布</h2>
                <p>管理你发布的失物和招领信息。</p>
            </div>
            <el-button type="primary" @click="$router.push('/publish')">发布新信息</el-button>
        </div>

        <el-card shadow="never">
            <el-table v-loading="loading" :data="records">
                <el-table-column label="类型" width="90">
                    <template #default="{ row }">
                        <el-tag :type="TYPE_TAG[row.itemType]">{{ TYPE_LABEL[row.itemType] }}</el-tag>
                    </template>
                </el-table-column>
                <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
                <el-table-column prop="category" label="分类" width="110" />
                <el-table-column label="状态" width="100">
                    <template #default="{ row }">
                        <el-tag :type="STATUS_TAG[row.status]">{{ STATUS_LABEL[row.status] }}</el-tag>
                    </template>
                </el-table-column>
                <el-table-column prop="matchCount" label="匹配数" width="90" align="center" />
                <el-table-column label="发布时间" width="160">
                    <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
                </el-table-column>
                <el-table-column label="操作" width="150" fixed="right">
                    <template #default="{ row }">
                        <el-button link type="primary" @click="$router.push(`/item/${row.id}`)">查看</el-button>
                        <el-button
                            v-if="row.status === 'PUBLISHED'"
                            link
                            type="danger"
                            @click="handleOffline(row)"
                        >
                            下架
                        </el-button>
                    </template>
                </el-table-column>
            </el-table>

            <div class="pagination">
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { myItems, offlineItem } from '@/api/item'
import { formatDateTime } from '@/utils/format'
import { STATUS_LABEL, STATUS_TAG, TYPE_LABEL, TYPE_TAG } from '@/config/item'

const loading = ref(false)
const records = ref([])
const total = ref(0)

const query = reactive({
    current: 1,
    size: 10
})

const fetchList = async () => {
    loading.value = true
    try {
        const data = await myItems(query)
        records.value = data.records || []
        total.value = data.total || 0
    } finally {
        loading.value = false
    }
}

const handleOffline = (row) => {
    ElMessageBox.confirm(`确定下架“${row.title}”吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
    }).then(async () => {
        await offlineItem(row.id)
        ElMessage.success('已下架')
        fetchList()
    }).catch(() => {
        // 用户取消
    })
}

onMounted(fetchList)
</script>
<style scoped lang="scss">
.my-items {
    max-width: 1200px;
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

    .pagination {
        margin-top: 20px;
        display: flex;
        justify-content: flex-end;
    }
}
</style>
