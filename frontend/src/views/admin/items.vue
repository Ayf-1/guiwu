<template>
    <div class="admin-items">
        <div class="page-head">
            <div>
                <h2>物品管理</h2>
                <p>查看全部状态，处理违规或过期信息。</p>
            </div>
        </div>

        <el-card shadow="never">
            <el-form :inline="true" class="filters">
                <el-form-item label="状态">
                    <el-select v-model="query.status" clearable placeholder="全部状态" style="width: 140px">
                        <el-option v-for="(label, value) in STATUS_LABEL" :key="value" :label="label" :value="value" />
                    </el-select>
                </el-form-item>
                <el-form-item label="类型">
                    <el-select v-model="query.itemType" clearable placeholder="全部类型" style="width: 120px">
                        <el-option label="失物" value="LOST" />
                        <el-option label="招领" value="FOUND" />
                    </el-select>
                </el-form-item>
                <el-form-item label="分类">
                    <el-select v-model="query.category" clearable placeholder="全部分类" style="width: 140px">
                        <el-option v-for="c in CATEGORIES" :key="c" :label="c" :value="c" />
                    </el-select>
                </el-form-item>
                <el-form-item label="区域">
                    <el-select v-model="query.area" clearable placeholder="全部区域" style="width: 130px">
                        <el-option v-for="a in AREAS" :key="a" :label="a" :value="a" />
                    </el-select>
                </el-form-item>
                <el-form-item label="关键词">
                    <el-input v-model="query.keyword" placeholder="标题或描述" clearable style="width: 180px" @keyup.enter="handleSearch" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" @click="handleSearch">查询</el-button>
                    <el-button @click="handleReset">重置</el-button>
                </el-form-item>
            </el-form>

            <el-table v-loading="loading" :data="records">
                <el-table-column label="物品" min-width="240">
                    <template #default="{ row }">
                        <div class="item-cell" @click="$router.push(`/item/${row.id}`)">
                            <div class="thumb">
                                <img v-if="row.coverUrl" :src="row.coverUrl" :alt="row.title" />
                                <el-icon v-else><Picture /></el-icon>
                            </div>
                            <div>
                                <div class="item-title">{{ row.title }}</div>
                                <div class="item-meta">{{ row.category }} · {{ row.area || '未填写区域' }}</div>
                            </div>
                        </div>
                    </template>
                </el-table-column>
                <el-table-column prop="publisherName" label="发布人" width="120" />
                <el-table-column label="类型" width="90">
                    <template #default="{ row }">
                        <el-tag :type="TYPE_TAG[row.itemType]">{{ TYPE_LABEL[row.itemType] }}</el-tag>
                    </template>
                </el-table-column>
                <el-table-column label="状态" width="100">
                    <template #default="{ row }">
                        <el-tag :type="STATUS_TAG[row.status]">{{ STATUS_LABEL[row.status] }}</el-tag>
                    </template>
                </el-table-column>
                <el-table-column prop="matchCount" label="匹配数" width="90" align="center" />
                <el-table-column label="发布时间" width="160">
                    <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
                </el-table-column>
                <el-table-column label="操作" width="170" fixed="right">
                    <template #default="{ row }">
                        <el-button link type="primary" @click="$router.push(`/item/${row.id}`)">查看</el-button>
                        <el-button
                            v-if="row.status !== 'OFFLINE'"
                            link
                            type="danger"
                            @click="handleOffline(row)"
                        >
                            下架
                        </el-button>
                        <el-button v-else link type="success" @click="handleRestore(row)">恢复</el-button>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminItemPage, adminOfflineItem, adminRestoreItem } from '@/api/admin'
import { formatDateTime } from '@/utils/format'
import { AREAS, CATEGORIES, STATUS_LABEL, STATUS_TAG, TYPE_LABEL, TYPE_TAG } from '@/config/item'

const loading = ref(false)
const records = ref([])
const total = ref(0)

const query = reactive({
    current: 1,
    size: 10,
    status: '',
    itemType: '',
    category: '',
    area: '',
    keyword: ''
})

const fetchList = async () => {
    loading.value = true
    try {
        const data = await adminItemPage(query)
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
    query.itemType = ''
    query.category = ''
    query.area = ''
    query.keyword = ''
    query.current = 1
    fetchList()
}

const handleOffline = (row) => {
    ElMessageBox.confirm(
        '下架后前台不可见，进行中的认领会被关闭。确定下架吗？',
        '提示',
        { confirmButtonText: '确定下架', cancelButtonText: '取消', type: 'warning' }
    ).then(async () => {
        await adminOfflineItem(row.id)
        ElMessage.success('已下架')
        fetchList()
    }).catch(() => {
        // 用户取消
    })
}

const handleRestore = (row) => {
    ElMessageBox.confirm('恢复后信息会重新出现在前台，并重新计算匹配。确定恢复吗？', '提示', {
        confirmButtonText: '确定恢复',
        cancelButtonText: '取消',
        type: 'warning'
    }).then(async () => {
        await adminRestoreItem(row.id)
        ElMessage.success('已恢复')
        fetchList()
    }).catch(() => {
        // 用户取消
    })
}

onMounted(fetchList)
</script>
<style scoped lang="scss">
.admin-items {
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

        .item-meta {
            font-size: 12px;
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
