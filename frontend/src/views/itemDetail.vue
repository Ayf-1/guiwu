<template>
    <div class="detail-page" v-loading="loading">
        <div class="back" @click="$router.push('/')">
            <el-icon><ArrowLeft /></el-icon>
            <span>返回列表</span>
        </div>

        <template v-if="item">
            <el-card shadow="never" class="detail-card">
                <div class="layout">
                    <div class="cover">
                        <img v-if="item.coverUrl" :src="item.coverUrl" :alt="item.title" />
                        <div v-else class="cover-empty">
                            <el-icon :size="46"><Picture /></el-icon>
                            <span>暂无图片</span>
                        </div>
                    </div>

                    <div class="info">
                        <div class="tags">
                            <el-tag :type="TYPE_TAG[item.itemType]" effect="dark">
                                {{ TYPE_LABEL[item.itemType] }}
                            </el-tag>
                            <el-tag :type="STATUS_TAG[item.status]">
                                {{ STATUS_LABEL[item.status] }}
                            </el-tag>
                        </div>

                        <h1>{{ item.title }}</h1>
                        <p class="desc">{{ item.description || '发布者没有填写详细描述。' }}</p>

                        <el-descriptions :column="2" border>
                            <el-descriptions-item label="分类">{{ item.category }}</el-descriptions-item>
                            <el-descriptions-item label="区域">{{ item.area || '-' }}</el-descriptions-item>
                            <el-descriptions-item label="地点">{{ item.location || '-' }}</el-descriptions-item>
                            <el-descriptions-item label="发生时间">{{ formatDateTime(item.eventTime) }}</el-descriptions-item>
                            <el-descriptions-item label="发布者">{{ item.publisherName }}</el-descriptions-item>
                            <el-descriptions-item label="发布时间">{{ formatDateTime(item.createdAt) }}</el-descriptions-item>
                        </el-descriptions>

                        <div class="contact">
                            <template v-if="item.contact">
                                <span class="label">联系方式：</span>
                                <span>{{ item.contact }}</span>
                            </template>
                            <span v-else class="hint">认领通过后可查看联系方式</span>
                        </div>

                        <div class="actions">
                            <template v-if="isOwner">
                                <el-button
                                    v-if="item.status !== 'OFFLINE'"
                                    type="danger"
                                    plain
                                    @click="handleOffline"
                                >
                                    下架信息
                                </el-button>
                                <el-button
                                    type="primary"
                                    plain
                                    @click="$router.push('/my-claims?tab=received')"
                                >
                                    查看认领申请
                                </el-button>
                            </template>
                            <template v-else>
                                <template v-if="myClaim">
                                    <el-tag :type="CLAIM_STATUS_TAG[myClaim.status]">
                                        {{ CLAIM_STATUS_LABEL[myClaim.status] }}
                                    </el-tag>
                                    <span class="note">你的认领申请</span>
                                    <el-button
                                        v-if="myClaim.status === 'REJECTED'"
                                        type="primary"
                                        plain
                                        @click="openClaimDialog"
                                    >
                                        重新申请
                                    </el-button>
                                </template>
                                <template v-else-if="item.status === 'CLAIMING'">
                                    <el-button disabled>已有同学发起认领</el-button>
                                </template>
                                <template v-else-if="item.status === 'COMPLETED'">
                                    <el-button disabled>该物品已完成认领</el-button>
                                </template>
                                <template v-else-if="item.status === 'PUBLISHED'">
                                    <el-button type="primary" @click="openClaimDialog">
                                        申请认领
                                    </el-button>
                                    <span v-if="matchId" class="note">基于匹配记录发起</span>
                                </template>
                            </template>
                        </div>
                    </div>
                </div>
            </el-card>

            <el-card v-if="isOwner" shadow="never" class="match-card">
                <template #header>
                    <div class="match-head">
                        <span class="match-head-title">可能的匹配</span>
                        <el-tag type="success" size="small">{{ matches.length }} 条</el-tag>
                    </div>
                </template>

                <div v-loading="matchesLoading">
                    <div v-if="matches.length" class="match-list">
                        <div
                            v-for="match in matches"
                            :key="match.id"
                            class="match-item"
                            @click="$router.push(`/item/${match.itemId}?matchId=${match.id}`)"
                        >
                            <div class="match-cover">
                                <img v-if="match.coverUrl" :src="match.coverUrl" :alt="match.title" />
                                <el-icon v-else :size="26"><Picture /></el-icon>
                            </div>
                            <div class="match-info">
                                <div class="match-title-row">
                                    <el-tag :type="TYPE_TAG[match.itemType]" size="small">
                                        {{ TYPE_LABEL[match.itemType] }}
                                    </el-tag>
                                    <span class="match-title">{{ match.title }}</span>
                                </div>
                                <div class="match-meta">
                                    {{ match.category }} · {{ match.area || '未填写区域' }}
                                    · {{ formatDateTime(match.eventTime) }}
                                </div>
                                <div class="match-scores">
                                    综合 <b>{{ percent(match.score) }}</b>
                                    <span v-if="match.imageScore !== null"> · 图片 {{ percent(match.imageScore) }}</span>
                                    · 文本 {{ percent(match.textScore) }}
                                </div>
                            </div>
                            <el-icon class="match-arrow"><ArrowRight /></el-icon>
                        </div>
                    </div>
                    <el-empty v-else description="暂时没有匹配到相似信息" :image-size="80" />
                </div>
            </el-card>
        </template>

        <el-empty v-else-if="!loading" description="信息不存在或已下架" />

        <el-dialog v-model="claimDialogVisible" title="申请认领" width="480px">
            <p class="claim-tip">请说明你与该物品的关系，方便发布者确认。</p>
            <el-input
                v-model="claimMessage"
                type="textarea"
                :rows="4"
                maxlength="500"
                show-word-limit
                placeholder="例如：这是我的校园卡，姓名李明，卡号后四位 1234"
            />
            <template #footer>
                <el-button @click="claimDialogVisible = false">取消</el-button>
                <el-button type="primary" :loading="claiming" @click="submitClaim">提交申请</el-button>
            </template>
        </el-dialog>
    </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { itemDetail, itemMatches, offlineItem } from '@/api/item'
import { createClaim, myClaimForItem } from '@/api/claim'
import { formatDateTime } from '@/utils/format'
import { STATUS_LABEL, STATUS_TAG, TYPE_LABEL, TYPE_TAG } from '@/config/item'
import { CLAIM_STATUS_LABEL, CLAIM_STATUS_TAG } from '@/config/claim'

const route = useRoute()
const loading = ref(false)
const matchesLoading = ref(false)
const item = ref(null)
const matches = ref([])
const myClaim = ref(null)
const claimDialogVisible = ref(false)
const claimMessage = ref('')
const claiming = ref(false)

const queryMatchId = Number(route.query.matchId)
const matchId = Number.isFinite(queryMatchId) && queryMatchId > 0 ? queryMatchId : null

const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')
const isOwner = computed(() =>
    item.value && String(item.value.publisherId) === String(userInfo.id)
)

const percent = (value) => {
    if (value === null || value === undefined) {
        return '-'
    }
    return Math.round(Number(value) * 100) + '%'
}

const loadMatches = async () => {
    if (!item.value || !isOwner.value) {
        return
    }
    matchesLoading.value = true
    try {
        matches.value = await itemMatches(item.value.id)
    } catch (e) {
        matches.value = []
    } finally {
        matchesLoading.value = false
    }
}

const loadMyClaim = async () => {
    if (!localStorage.getItem('token') || !item.value || isOwner.value) {
        myClaim.value = null
        return
    }
    try {
        myClaim.value = await myClaimForItem(item.value.id)
    } catch (e) {
        myClaim.value = null
    }
}

const loadDetail = async () => {
    loading.value = true
    try {
        item.value = await itemDetail(route.params.id)
        await loadMatches()
        await loadMyClaim()
    } catch (e) {
        item.value = null
    } finally {
        loading.value = false
    }
}

const openClaimDialog = () => {
    if (!localStorage.getItem('token')) {
        ElMessage.warning('请先登录后再申请认领')
        return
    }
    claimMessage.value = ''
    claimDialogVisible.value = true
}

const submitClaim = async () => {
    if (!claimMessage.value.trim()) {
        ElMessage.warning('请填写认领说明')
        return
    }
    claiming.value = true
    try {
        myClaim.value = await createClaim({
            itemId: item.value.id,
            matchId,
            message: claimMessage.value.trim()
        })
        claimDialogVisible.value = false
        ElMessage.success('认领申请已提交，等待发布者处理')
    } finally {
        claiming.value = false
    }
}

const handleOffline = () => {
    ElMessageBox.confirm('下架后其他同学将看不到这条信息，确定继续吗？', '提示', {
        confirmButtonText: '确定下架',
        cancelButtonText: '取消',
        type: 'warning'
    }).then(async () => {
        await offlineItem(item.value.id)
        ElMessage.success('已下架')
        await loadDetail()
    }).catch(() => {
        // 用户取消
    })
}

onMounted(loadDetail)
</script>
<style scoped lang="scss">
.detail-page {
    max-width: 1100px;
    margin: 0 auto;
    padding: 28px 20px 50px;

    .back {
        display: inline-flex;
        align-items: center;
        gap: 4px;
        margin-bottom: 16px;
        color: #6b7280;
        cursor: pointer;

        &:hover {
            color: #2f6f5e;
        }
    }

    .detail-card {
        border-radius: 12px;
    }

    .claim-tip {
        margin-bottom: 12px;
        color: #6b7280;
        font-size: 14px;
    }

    .layout {
        display: grid;
        grid-template-columns: 420px 1fr;
        gap: 30px;
    }

    .cover {
        height: 340px;
        border-radius: 10px;
        overflow: hidden;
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
            gap: 8px;
            color: #9ca3af;
        }
    }

    .info {
        .tags {
            display: flex;
            gap: 8px;
            margin-bottom: 12px;
        }

        h1 {
            font-size: 28px;
            color: #1f2937;
            margin-bottom: 12px;
        }

        .desc {
            color: #4b5563;
            line-height: 1.7;
            margin-bottom: 18px;
            white-space: pre-wrap;
        }

        .contact {
            margin-top: 16px;
            color: #1f2937;

            .label {
                color: #6b7280;
            }

            .hint {
                color: #9ca3af;
                font-size: 14px;
            }
        }

        .actions {
            margin-top: 24px;
            display: flex;
            align-items: center;
            gap: 12px;

            .note {
                font-size: 13px;
                color: #9ca3af;
            }
        }
    }

    .match-card {
        margin-top: 20px;
        border-radius: 12px;

        .match-head {
            display: flex;
            align-items: center;
            gap: 10px;

            .match-head-title {
                font-size: 18px;
                font-weight: 600;
                color: #1f2937;
            }
        }

        .match-list {
            display: flex;
            flex-direction: column;
            gap: 12px;
        }

        .match-item {
            display: flex;
            align-items: center;
            gap: 14px;
            padding: 12px;
            border: 1px solid #e5e7eb;
            border-radius: 10px;
            cursor: pointer;
            transition: all 0.2s ease;

            &:hover {
                border-color: #b9d3ca;
                background: #f8fbfa;
            }

            .match-cover {
                width: 72px;
                height: 72px;
                border-radius: 8px;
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

            .match-info {
                flex: 1;

                .match-title-row {
                    display: flex;
                    align-items: center;
                    gap: 8px;

                    .match-title {
                        font-size: 16px;
                        font-weight: 600;
                        color: #1f2937;
                    }
                }

                .match-meta {
                    margin-top: 6px;
                    font-size: 13px;
                    color: #6b7280;
                }

                .match-scores {
                    margin-top: 6px;
                    font-size: 13px;
                    color: #2f6f5e;
                }
            }

            .match-arrow {
                color: #9ca3af;
            }
        }
    }
}

@media (max-width: 900px) {
    .detail-page .layout {
        grid-template-columns: 1fr;
    }
}
</style>
