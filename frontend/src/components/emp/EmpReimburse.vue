<template>
  <div class="emp-reimburse oa-bg">
    <!-- 顶部标题区 -->
    <header class="page-header">
      <div class="header-icon"><el-icon :size="26"><Money /></el-icon></div>
      <div class="header-text">
        <h1 class="page-title">报销申请</h1>
        <p class="page-subtitle">提交报销单并上传发票，审批进度实时可查</p>
      </div>
    </header>

    <!-- 统计卡片 -->
    <div class="stat-row">
      <div class="stat-card pending">
        <div class="stat-num">{{ stat.pending }}</div>
        <div class="stat-label">待审批</div>
      </div>
      <div class="stat-card approved">
        <div class="stat-num">{{ stat.approved }}</div>
        <div class="stat-label">已批准</div>
      </div>
      <div class="stat-card rejected">
        <div class="stat-num">{{ stat.rejected }}</div>
        <div class="stat-label">已拒绝</div>
      </div>
      <div class="stat-card total">
        <div class="stat-num">{{ formatMoney(stat.total) }}</div>
        <div class="stat-label">报销总额</div>
      </div>
    </div>

    <!-- 申请表单 -->
    <el-card class="form-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span class="card-title"><el-icon><EditPen /></el-icon> 提交报销单</span>
        </div>
      </template>

      <el-form :model="form" label-width="96px" :rules="rules" ref="formRef" class="reimburse-form">
        <el-row :gutter="24">
          <el-col :span="12">
            <el-form-item label="报销类型" prop="type">
              <el-select v-model="form.type" placeholder="请选择报销类型" style="width: 100%">
                <el-option label="餐饮费" value="餐饮费" />
                <el-option label="交通费" value="交通费" />
                <el-option label="住宿费" value="住宿费" />
                <el-option label="办公用品" value="办公用品" />
                <el-option label="其他" value="其他" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="报销金额" prop="amount">
              <el-input-number
                v-model="form.amount"
                :min="0.01"
                :precision="2"
                :controls="false"
                style="width: 100%"
              />
              <span class="amount-hint">单位：元（保留两位小数）</span>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="报销事由" prop="reason">
          <el-input
            v-model="form.reason"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="请填写报销事由，例如：出差上海交通费"
          />
        </el-form-item>

        <el-form-item label="发票附件">
          <el-upload
            ref="uploadRef"
            class="reimburse-upload"
            action="#"
            drag
            :auto-upload="false"
            :limit="1"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
            accept="image/*,.pdf"
          >
            <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
            <div class="el-upload__text">将发票文件拖到此处，或<em>点击上传</em></div>
            <template #tip>
              <div class="el-upload__tip">支持图片或 PDF，单个文件不超过 10MB</div>
            </template>
          </el-upload>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :icon="Promotion" @click="submit">提交申请</el-button>
          <el-button :icon="RefreshLeft" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 报销记录 -->
    <el-card class="list-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span class="card-title"><el-icon><Tickets /></el-icon> 我的报销记录</span>
          <el-button text type="primary" :icon="Refresh" @click="loadList">刷新</el-button>
        </div>
      </template>
      <el-table :data="tableData" v-loading="loading" border stripe class="reimburse-table">
        <el-table-column type="index" label="#" width="55" align="center" />
        <el-table-column prop="apply_time" label="申请时间" min-width="160" align="center" />
        <el-table-column prop="type" label="报销类型" min-width="120" align="center">
          <template #default="{ row }">
            <el-tag effect="plain" type="info">{{ row.type }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" min-width="120" align="center">
          <template #default="{ row }">
            <span class="amount-text">{{ formatMoney(row.amount) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="事由" min-width="200" show-overflow-tooltip />
        <el-table-column label="发票" min-width="110" align="center">
          <template #default="{ row }">
            <el-button v-if="row.invoice" link type="primary" :icon="Paperclip" @click="preview(row.invoice)">查看</el-button>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="审批状态" min-width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="approver" label="审批人" min-width="110" align="center" />
        <el-table-column prop="remark" label="审批备注" min-width="150" show-overflow-tooltip />
      </el-table>
    </el-card>

    <!-- 发票预览 -->
    <el-dialog v-model="previewVisible" title="发票预览" width="60%" align-center>
      <div class="preview-box">
        <img v-if="previewUrl && isImage(previewUrl)" :src="previewUrl" class="preview-img" />
        <div v-else class="preview-file">
          <el-icon :size="48"><Document /></el-icon>
          <p>该附件不支持图片预览，可点击下载查看：</p>
          <el-button type="primary" link :icon="Download" @click="downloadFile(previewUrl)">{{ previewName }}</el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {
  Money, EditPen, UploadFilled, Promotion, RefreshLeft, Refresh,
  Tickets, Paperclip, Document, Download
} from '@element-plus/icons-vue'
import axios from 'axios'

const formRef = ref<any>(null)
const uploadRef = ref<any>(null)
const loading = ref(false)
const tableData = ref<any[]>([])
const previewVisible = ref(false)
const previewUrl = ref('')

const selectedFile = ref<File | null>(null)

const form = reactive({
  type: '',
  amount: null as number | null,
  reason: ''
})

const rules = {
  type: [{ required: true, message: '请选择报销类型', trigger: 'change' }],
  amount: [
    { required: true, message: '请输入报销金额', trigger: 'blur' },
    { type: 'number', min: 0.01, message: '金额必须大于 0', trigger: 'blur' }
  ],
  reason: [{ required: true, message: '请填写报销事由', trigger: 'blur' }]
}

const stat = reactive({ pending: 0, approved: 0, rejected: 0, total: 0 })

const previewName = computed(() => {
  const parts = (previewUrl.value || '').split('/')
  return parts[parts.length - 1] || '附件'
})

const formatMoney = (val: any) => {
  const n = Number(val)
  if (isNaN(n)) return '¥0.00'
  return '¥' + n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const handleFileChange = (file: any) => {
  selectedFile.value = file.raw
}

const handleFileRemove = () => {
  selectedFile.value = null
}

const submit = async () => {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  const data = new FormData()
  data.append('type', form.type)
  data.append('amount', String(form.amount))
  data.append('reason', form.reason)
  if (selectedFile.value) {
    data.append('invoice', selectedFile.value)
  }

  try {
    const res = await axios.post('/api/v1/employee/reimburse', data, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.data?.code === 200) {
      ElMessage.success('提交成功')
      reset()
      loadList()
    } else {
      ElMessage.error(res.data?.message || '提交失败')
    }
  } catch (e) {
    console.error(e)
    ElMessage.error('提交失败')
  }
}

const reset = () => {
  form.type = ''
  form.amount = null
  form.reason = ''
  selectedFile.value = null
  uploadRef.value?.clearFiles?.()
  formRef.value?.resetFields?.()
}

const loadList = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/employee/reimburse')
    if (res.data?.code === 200) {
      tableData.value = res.data.data || []
      stat.pending = tableData.value.filter((r: any) => r.status === '待审批').length
      stat.approved = tableData.value.filter((r: any) => r.status === '已批准').length
      stat.rejected = tableData.value.filter((r: any) => r.status === '已拒绝').length
      stat.total = tableData.value.reduce((sum: number, r: any) => sum + (Number(r.amount) || 0), 0)
    } else {
      ElMessage.error(res.data?.message || '获取记录失败')
    }
  } catch (e) {
    console.error(e)
    ElMessage.error('获取记录失败')
  } finally {
    loading.value = false
  }
}

const statusType = (status: string) => {
  if (status === '已批准') return 'success'
  if (status === '已拒绝') return 'danger'
  return 'warning'
}

const preview = (url: string) => {
  previewUrl.value = url
  previewVisible.value = true
}

const isImage = (url: string) => /\.(jpg|jpeg|png|gif|webp|bmp)$/i.test(url)

const downloadFile = (url: string) => window.open(url, '_blank')

onMounted(loadList)
</script>

<style scoped>
.emp-reimburse {
  padding: 24px 28px;
  min-height: 100%;
}

/* 顶部标题 */
.page-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
  padding: 18px 26px;
  border-radius: 16px;
  background: linear-gradient(120deg, #4a7be0 0%, #6a4af0 100%);
  color: #fff;
  box-shadow: 0 10px 30px rgba(74, 123, 224, 0.35);
}
.header-icon {
  width: 52px; height: 52px;
  display: flex; align-items: center; justify-content: center;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(4px);
}
.header-text { line-height: 1.3; }
.page-title { margin: 0; font-size: 22px; font-weight: 700; letter-spacing: 1px; }
.page-subtitle { margin: 4px 0 0; font-size: 13px; opacity: 0.92; }

/* 统计卡片 */
.stat-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
  margin-bottom: 22px;
}
.stat-card {
  border-radius: 14px;
  padding: 18px 22px;
  color: #fff;
  box-shadow: 0 8px 22px rgba(0, 0, 0, 0.08);
  transition: transform 0.2s ease;
}
.stat-card:hover { transform: translateY(-3px); }
.stat-card.pending  { background: linear-gradient(120deg, #ffb547 0%, #ff8c42 100%); }
.stat-card.approved { background: linear-gradient(120deg, #36d399 0%, #1fae7a 100%); }
.stat-card.rejected { background: linear-gradient(120deg, #fb7185 0%, #e11d48 100%); }
.stat-card.total    { background: linear-gradient(120deg, #5b8def 0%, #7c5cff 100%); }
.stat-num { font-size: 26px; font-weight: 800; }
.stat-label { font-size: 13px; opacity: 0.95; margin-top: 2px; }

/* 卡片通用 */
.form-card, .list-card {
  border-radius: 16px;
  border: none;
  margin-bottom: 22px;
}
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.card-title {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.reimburse-form { padding: 6px 8px; }
.amount-hint { margin-left: 10px; color: #909399; font-size: 12px; }

.reimburse-upload :deep(.el-upload-dragger) {
  padding: 18px;
  border-radius: 12px;
}
.reimburse-upload :deep(.el-upload__tip) {
  color: #909399;
  font-size: 12px;
}

/* 表格 */
.reimburse-table { border-radius: 12px; overflow: hidden; }
.amount-text { font-weight: 600; color: #0ba360; }
.muted { color: #c0c4cc; }

/* 附件预览 */
.preview-box {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 200px;
}
.preview-img { max-width: 100%; max-height: 60vh; border-radius: 8px; }
.preview-file { text-align: center; color: #606266; }
.preview-file p { margin: 12px 0; }
</style>
