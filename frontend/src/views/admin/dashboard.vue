<template>
    <div class="dashboard" v-loading="loading">
        <div class="page-head">
            <h2>数据看板</h2>
            <p>平台运营概览，统计范围为当前数据库。</p>
        </div>

        <div class="stats">
            <div v-for="stat in stats" :key="stat.label" class="stat-card">
                <span class="label">{{ stat.label }}</span>
                <span class="value">{{ stat.value }}</span>
                <span v-if="stat.hint" class="hint">{{ stat.hint }}</span>
            </div>
        </div>

        <div class="charts">
            <el-card shadow="never" class="chart-card wide">
                <template #header><span class="card-title">近 7 天发布与认领</span></template>
                <div ref="trendRef" class="chart"></div>
            </el-card>
            <el-card shadow="never" class="chart-card">
                <template #header><span class="card-title">物品分类分布</span></template>
                <div ref="categoryRef" class="chart"></div>
            </el-card>
            <el-card shadow="never" class="chart-card">
                <template #header><span class="card-title">区域分布</span></template>
                <div ref="areaRef" class="chart"></div>
            </el-card>
        </div>
    </div>
</template>
<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import * as echarts from 'echarts'
import { getAnalyticsOverview } from '@/api/admin'

const loading = ref(false)
const data = ref(null)
const trendRef = ref()
const categoryRef = ref()
const areaRef = ref()

let trendChart = null
let categoryChart = null
let areaChart = null

const COLORS = ['#2f6f5e', '#8ab6a9', '#d9a441', '#5b7c99', '#c96b5b', '#7a8f6a', '#9b8bb4']

const percent = (value) => `${(Number(value || 0) * 100).toFixed(1)}%`

const stats = computed(() => {
    if (!data.value) {
        return []
    }
    const overview = data.value
    return [
        { label: '用户数', value: overview.userCount },
        { label: '物品总数', value: overview.itemCount },
        { label: '当前在架', value: overview.publishedCount },
        { label: '匹配记录', value: overview.matchCount },
        {
            label: '认领单',
            value: overview.claimCount,
            hint: `已完成 ${overview.completedClaimCount}`
        },
        { label: '认领完成率', value: percent(overview.claimCompletionRate) },
        { label: '匹配覆盖率', value: percent(overview.matchRate) }
    ]
})

const fetchOverview = async () => {
    loading.value = true
    try {
        data.value = await getAnalyticsOverview()
    } finally {
        loading.value = false
    }
}

const initCharts = () => {
    if (!data.value) {
        return
    }
    const overview = data.value

    trendChart = echarts.init(trendRef.value)
    trendChart.setOption({
        color: [COLORS[0], COLORS[2]],
        tooltip: { trigger: 'axis' },
        legend: { top: 0, left: 'center', data: ['发布', '认领'] },
        grid: { left: 40, right: 20, top: 50, bottom: 30 },
        xAxis: { type: 'category', data: overview.trend.map((item) => item.date) },
        yAxis: { type: 'value', minInterval: 1 },
        series: [
            {
                name: '发布',
                type: 'line',
                smooth: true,
                data: overview.trend.map((item) => item.items),
                areaStyle: { opacity: 0.08 }
            },
            {
                name: '认领',
                type: 'line',
                smooth: true,
                data: overview.trend.map((item) => item.claims),
                areaStyle: { opacity: 0.08 }
            }
        ]
    })

    categoryChart = echarts.init(categoryRef.value)
    categoryChart.setOption({
        color: COLORS,
        tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
        series: [
            {
                type: 'pie',
                radius: ['45%', '70%'],
                data: overview.categoryDistribution,
                label: { formatter: '{b}\n{c}' }
            }
        ]
    })

    areaChart = echarts.init(areaRef.value)
    areaChart.setOption({
        color: [COLORS[1]],
        tooltip: { trigger: 'axis' },
        grid: { left: 40, right: 20, top: 20, bottom: 30 },
        xAxis: { type: 'category', data: overview.areaDistribution.map((item) => item.name) },
        yAxis: { type: 'value', minInterval: 1 },
        series: [
            {
                type: 'bar',
                data: overview.areaDistribution.map((item) => item.value),
                barMaxWidth: 36,
                itemStyle: { borderRadius: [6, 6, 0, 0] }
            }
        ]
    })
}

const handleResize = () => {
    ;[trendChart, categoryChart, areaChart].forEach((chart) => chart && chart.resize())
}

onMounted(async () => {
    await fetchOverview()
    await nextTick()
    initCharts()
    window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
    window.removeEventListener('resize', handleResize)
    ;[trendChart, categoryChart, areaChart].forEach((chart) => chart && chart.dispose())
})
</script>
<style scoped lang="scss">
.dashboard {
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

    .stats {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
        gap: 14px;
        margin-bottom: 20px;
    }

    .stat-card {
        background: #fff;
        border: 1px solid #e5e7eb;
        border-radius: 10px;
        padding: 16px;
        display: flex;
        flex-direction: column;
        gap: 8px;

        .label {
            color: #6b7280;
            font-size: 13px;
        }

        .value {
            font-size: 26px;
            font-weight: 600;
            color: #1f2937;
        }

        .hint {
            color: #9ca3af;
            font-size: 12px;
        }
    }

    .charts {
        display: grid;
        grid-template-columns: repeat(2, 1fr);
        gap: 16px;

        .wide {
            grid-column: span 2;
        }

        .card-title {
            font-size: 15px;
            font-weight: 600;
            color: #1f2937;
        }

        .chart {
            height: 300px;
        }
    }
}

@media (max-width: 900px) {
    .dashboard .charts {
        grid-template-columns: 1fr;

        .wide {
            grid-column: span 1;
        }
    }
}
</style>
