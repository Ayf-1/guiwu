<template>
    <div class="home">
        <section class="banner">
            <div class="banner-inner">
                <div class="banner-text">
                    <h1>让每一件失物，都有回音</h1>
                    <p>发布丢失或拾取信息，归物会帮你寻找可能匹配的那一条。</p>
                </div>
                <el-button class="publish-btn" size="large" @click="goPublish">
                    <el-icon><Plus /></el-icon>
                    <span>发布信息</span>
                </el-button>
            </div>
        </section>

        <section class="content">
            <div class="toolbar">
                <el-radio-group v-model="query.itemType" @change="handleSearch">
                    <el-radio-button value="">全部</el-radio-button>
                    <el-radio-button value="LOST">失物</el-radio-button>
                    <el-radio-button value="FOUND">招领</el-radio-button>
                </el-radio-group>

                <div class="filters">
                    <el-input
                        v-model="query.keyword"
                        class="keyword"
                        placeholder="搜索物品名称或描述"
                        clearable
                        @keyup.enter="handleSearch"
                    />
                    <el-select v-model="query.category" class="select" placeholder="全部分类" clearable>
                        <el-option v-for="c in CATEGORIES" :key="c" :label="c" :value="c" />
                    </el-select>
                    <el-select v-model="query.area" class="select" placeholder="全部区域" clearable>
                        <el-option v-for="a in AREAS" :key="a" :label="a" :value="a" />
                    </el-select>
                    <el-button type="primary" @click="handleSearch">搜索</el-button>
                    <el-button @click="handleReset">重置</el-button>
                </div>
            </div>

            <div v-loading="loading" class="list">
                <div v-if="records.length" class="grid">
                    <ItemCard v-for="item in records" :key="item.id" :item="item" />
                </div>
                <el-empty v-else description="暂时没有相关信息" />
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
        </section>
    </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import ItemCard from '@/components/ItemCard.vue'
import { itemPage } from '@/api/item'
import { AREAS, CATEGORIES } from '@/config/item'

const router = useRouter()
const loading = ref(false)
const records = ref([])
const total = ref(0)

const query = reactive({
    current: 1,
    size: 12,
    itemType: '',
    category: '',
    area: '',
    keyword: ''
})

const fetchList = async () => {
    loading.value = true
    try {
        const data = await itemPage(query)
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
    query.itemType = ''
    query.category = ''
    query.area = ''
    query.keyword = ''
    query.current = 1
    fetchList()
}

const goPublish = () => {
    if (localStorage.getItem('token')) {
        router.push('/publish')
    } else {
        router.push('/auth/login')
    }
}

onMounted(fetchList)
</script>
<style scoped lang="scss">
.home {
    .banner {
        background: linear-gradient(120deg, #2f6f5e 0%, #24584a 100%);
        color: #fff;
        padding: 56px 20px;

        .banner-inner {
            max-width: 1200px;
            margin: 0 auto;
            display: flex;
            align-items: center;
            justify-content: space-between;
            gap: 20px;

            h1 {
                font-size: 34px;
                margin-bottom: 12px;
            }

            p {
                font-size: 16px;
                color: rgba(255, 255, 255, 0.82);
            }
        }

        .publish-btn {
            background: #fff;
            color: #2f6f5e;
            border: none;
            font-weight: 600;
        }
    }

    .content {
        max-width: 1200px;
        margin: 0 auto;
        padding: 28px 20px 40px;
    }

    .toolbar {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: 16px;
        flex-wrap: wrap;
        margin-bottom: 20px;

        .filters {
            display: flex;
            align-items: center;
            gap: 10px;
            flex-wrap: wrap;

            .keyword {
                width: 220px;
            }

            .select {
                width: 140px;
            }
        }
    }

    .grid {
        display: grid;
        grid-template-columns: repeat(4, 1fr);
        gap: 18px;
    }

    .pagination {
        margin-top: 28px;
        display: flex;
        justify-content: center;
    }
}

@media (max-width: 1000px) {
    .home .grid {
        grid-template-columns: repeat(3, 1fr);
    }
}

@media (max-width: 760px) {
    .home {
        .banner .banner-inner {
            flex-direction: column;
            align-items: flex-start;
        }

        .grid {
            grid-template-columns: repeat(2, 1fr);
        }
    }
}
</style>
