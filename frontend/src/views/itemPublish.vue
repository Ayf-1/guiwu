<template>
    <div class="publish-page">
        <div class="page-head">
            <div>
                <h2>发布信息</h2>
                <p>信息越具体，越容易被匹配到。</p>
            </div>
            <el-button @click="$router.back()">返回</el-button>
        </div>

        <el-card class="form-card" shadow="never">
            <el-form
                ref="formRef"
                :model="form"
                :rules="rules"
                label-width="96px"
                label-position="right"
            >
                <el-form-item label="信息类型" prop="itemType">
                    <el-radio-group v-model="form.itemType">
                        <el-radio-button value="LOST">我丢了东西</el-radio-button>
                        <el-radio-button value="FOUND">我捡到东西</el-radio-button>
                    </el-radio-group>
                </el-form-item>

                <el-form-item label="标题" prop="title">
                    <el-input v-model="form.title" maxlength="100" show-word-limit placeholder="例如：在图书馆三楼捡到一张校园卡" />
                </el-form-item>

                <el-form-item label="详细描述" prop="description">
                    <el-input
                        v-model="form.description"
                        type="textarea"
                        :rows="5"
                        maxlength="1000"
                        show-word-limit
                        placeholder="描述物品特征、颜色、品牌，以及丢失或拾取时的情形"
                    />
                </el-form-item>

                <el-row :gutter="20">
                    <el-col :span="12">
                        <el-form-item label="物品分类" prop="category">
                            <el-select v-model="form.category" placeholder="请选择分类" style="width: 100%">
                                <el-option v-for="c in CATEGORIES" :key="c" :label="c" :value="c" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="区域" prop="area">
                            <el-select v-model="form.area" placeholder="请选择区域" style="width: 100%">
                                <el-option v-for="a in AREAS" :key="a" :label="a" :value="a" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                </el-row>

                <el-form-item label="具体地点" prop="location">
                    <el-input v-model="form.location" maxlength="200" placeholder="例如：图书馆三楼靠窗自习区" />
                </el-form-item>

                <el-form-item label="发生时间" prop="eventTime">
                    <el-date-picker
                        v-model="form.eventTime"
                        type="datetime"
                        placeholder="选择丢失或拾取的时间"
                        value-format="YYYY-MM-DD HH:mm:ss"
                        style="width: 100%"
                    />
                </el-form-item>

                <el-form-item label="联系方式" prop="contact">
                    <el-input v-model="form.contact" maxlength="100" placeholder="手机号 / 微信 / QQ，仅认领通过后展示" />
                </el-form-item>

                <el-form-item label="物品照片">
                    <el-upload
                        class="cover-uploader"
                        :show-file-list="false"
                        :http-request="handleUpload"
                        :before-upload="beforeUpload"
                        accept="image/*"
                    >
                        <img v-if="form.coverUrl" :src="form.coverUrl" class="cover-preview" alt="物品照片" />
                        <div v-else v-loading="uploading" class="cover-placeholder">
                            <el-icon :size="26"><Plus /></el-icon>
                            <span>上传照片（可选）</span>
                        </div>
                    </el-upload>
                    <p class="upload-tip">支持 jpg / png / webp，不超过 5MB。照片会用于图像指纹匹配。</p>
                </el-form-item>

                <el-form-item>
                    <el-button type="primary" :loading="saving" @click="handleSubmit">提交发布</el-button>
                    <el-button @click="$router.push('/')">取消</el-button>
                </el-form-item>
            </el-form>
        </el-card>
    </div>
</template>
<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createItem, uploadImage } from '@/api/item'
import { AREAS, CATEGORIES } from '@/config/item'

const route = useRoute()
const router = useRouter()
const formRef = ref()
const saving = ref(false)
const uploading = ref(false)

const form = reactive({
    itemType: route.query.type === 'FOUND' ? 'FOUND' : 'LOST',
    title: '',
    description: '',
    category: '',
    area: '',
    location: '',
    eventTime: '',
    contact: '',
    coverUrl: ''
})

const rules = {
    itemType: [{ required: true, message: '请选择信息类型', trigger: 'change' }],
    title: [
        { required: true, message: '请填写标题', trigger: 'blur' },
        { min: 2, max: 100, message: '标题长度必须在 2 到 100 个字符之间', trigger: 'blur' }
    ],
    category: [{ required: true, message: '请选择物品分类', trigger: 'change' }],
    contact: [{ required: true, message: '请填写联系方式', trigger: 'blur' }]
}

const beforeUpload = (file) => {
    if (!file.type.startsWith('image/')) {
        ElMessage.error('只能上传图片文件')
        return false
    }
    if (file.size > 5 * 1024 * 1024) {
        ElMessage.error('图片不能超过 5MB')
        return false
    }
    return true
}

const handleUpload = async ({ file }) => {
    uploading.value = true
    try {
        const res = await uploadImage(file)
        form.coverUrl = res.url
        ElMessage.success('图片上传成功')
    } finally {
        uploading.value = false
    }
}

const handleSubmit = async () => {
    if (!formRef.value) {
        return
    }
    await formRef.value.validate()
    saving.value = true
    try {
        const data = await createItem(form)
        ElMessage.success('发布成功')
        router.push(`/item/${data.id}`)
    } finally {
        saving.value = false
    }
}
</script>
<style scoped lang="scss">
.publish-page {
    max-width: 860px;
    margin: 0 auto;
    padding: 32px 20px 50px;

    .page-head {
        display: flex;
        align-items: flex-start;
        justify-content: space-between;
        margin-bottom: 20px;

        h2 {
            font-size: 26px;
            color: #1f2937;
            margin-bottom: 8px;
        }

        p {
            color: #6b7280;
        }
    }

    .form-card {
        border-radius: 10px;
    }

    .cover-uploader {
        .cover-preview {
            width: 180px;
            height: 130px;
            object-fit: cover;
            border-radius: 8px;
            border: 1px solid #e5e7eb;
        }

        .cover-placeholder {
            width: 180px;
            height: 130px;
            border: 1px dashed #cbd5e1;
            border-radius: 8px;
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            gap: 6px;
            color: #9ca3af;
            font-size: 13px;
            background: #f9fafb;
        }
    }

    .upload-tip {
        margin-top: 8px;
        font-size: 12px;
        color: #9ca3af;
    }
}
</style>
