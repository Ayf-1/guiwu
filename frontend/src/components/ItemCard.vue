<template>
    <div class="item-card" @click="goDetail">
        <div class="cover">
            <img v-if="item.coverUrl" :src="item.coverUrl" :alt="item.title" />
            <div v-else class="cover-empty">
                <el-icon :size="34"><Picture /></el-icon>
                <span>暂无图片</span>
            </div>
            <el-tag class="type-tag" :type="TYPE_TAG[item.itemType]" effect="dark" size="small">
                {{ TYPE_LABEL[item.itemType] }}
            </el-tag>
            <el-tag v-if="item.status === 'CLAIMING'" class="status-tag" type="warning" effect="dark" size="small">
                认领中
            </el-tag>
        </div>
        <div class="info">
            <h3 class="title" :title="item.title">{{ item.title }}</h3>
            <div class="meta">
                <span>{{ item.category }}</span>
                <span v-if="item.area">· {{ item.area }}</span>
            </div>
            <p class="location">{{ item.location || '未填写具体地点' }}</p>
            <div class="footer">
                <span>{{ formatDateTime(item.eventTime || item.createdAt) }}</span>
                <span v-if="item.matchCount > 0" class="match">已匹配 {{ item.matchCount }} 条</span>
            </div>
        </div>
    </div>
</template>
<script setup>
import { useRouter } from 'vue-router'
import { formatDateTime } from '@/utils/format'
import { TYPE_LABEL, TYPE_TAG } from '@/config/item'

const props = defineProps({
    item: {
        type: Object,
        required: true
    }
})

const router = useRouter()

const goDetail = () => {
    router.push(`/item/${props.item.id}`)
}
</script>
<style scoped lang="scss">
.item-card {
    background: #fff;
    border: 1px solid #e5e7eb;
    border-radius: 10px;
    overflow: hidden;
    cursor: pointer;
    transition: all 0.2s ease;

    &:hover {
        transform: translateY(-3px);
        box-shadow: 0 10px 24px rgba(31, 41, 55, 0.1);
        border-color: #b9d3ca;
    }

    .cover {
        position: relative;
        height: 170px;
        background: #f3f4f6;

        img {
            width: 100%;
            height: 100%;
            object-fit: cover;
        }

        .cover-empty {
            height: 100%;
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            gap: 6px;
            color: #9ca3af;
            font-size: 13px;
        }

        .type-tag {
            position: absolute;
            left: 10px;
            top: 10px;
        }

        .status-tag {
            position: absolute;
            right: 10px;
            top: 10px;
        }
    }

    .info {
        padding: 12px 14px 14px;

        .title {
            font-size: 16px;
            font-weight: 600;
            color: #1f2937;
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
        }

        .meta {
            margin-top: 8px;
            font-size: 13px;
            color: #6b7280;
        }

        .location {
            margin-top: 6px;
            font-size: 13px;
            color: #9ca3af;
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
        }

        .footer {
            margin-top: 12px;
            display: flex;
            align-items: center;
            justify-content: space-between;
            font-size: 12px;
            color: #9ca3af;

            .match {
                color: #2f6f5e;
                font-weight: 600;
            }
        }
    }
}
</style>
