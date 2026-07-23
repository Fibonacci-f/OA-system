<template>
  <div class="notification-manage oa-bg">
    <!-- 顶部标题区 -->
    <header class="page-header">
      <div class="header-icon"><el-icon :size="26"><Bell /></el-icon></div>
      <div class="header-text">
        <h1 class="page-title">📢 通知管理</h1>
        <p class="page-subtitle">发布系统通知与公告，支持附件、置顶、紧急标记与已读统计</p>
      </div>
      <el-button type="primary" :icon="Promotion" class="publish-btn" @click="openCreate">发布公告</el-button>
    </header>

    <!-- 工具栏 -->
    <div class="toolbar-card">
      <el-input
        v-model="keyword"
        placeholder="搜索标题或正文"
        clearable
        :prefix-icon="Search"
        style="width: 280px"
        @keyup.enter="loadList"
        @clear="loadList"
      />
      <el-button type="primary" plain :icon="Refresh" @click="loadList">查询</el-button>
    </div>

    <!-- 数据表格 -->
    <el-card class="table-card" shadow="hover">
      <el-table :data="tableData" v-loading="loading" border stripe class="noti-table">
        <el-table-column type="index" label="#" width="55" align="center" />
        <el-table-column label="标题" min-width="220">
          <template #default="{ row }">
            <div class="title-cell">
              <span class="title-text">{{ row.title }}</span>
              <el-icon v-if="row.attachment" class="attach-icon" :size="14"><Paperclip /></el-icon>
              <el-tag v-if="row.is_top === 1" size="small" type="warning" effect="dark">置顶</el-tag>
              <el-tag v-if="row.is_urgent === 1" size="small" type="danger" effect="dark">紧急</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="publisher" label="发布人" min-width="100" align="center" />
        <el-table-column prop="create_time" label="发布时间" min-width="165" align="center" />
        <el-table-column label="已读" min-width="80" align="center">
          <template #default="{ row }">
            <el-tag effect="plain" type="success">{{ row.readCount || 0 }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="附件" min-width="110" align="center">
          <template #default="{ row }">
            <el-button v-if="row.attachment" link type="primary" :icon="Document" @click="openAttachment(row.attachment)">查看</el-button>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="230" align="center" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openEdit(row)">编辑</el-button>
            <el-button
              size="small"
              :type="row.is_top === 1 ? 'warning' : 'success'"
              link
              @click="toggleTop(row)"
            >{{ row.is_top === 1 ? '取消置顶' : '置顶' }}</el-button>
            <el-button size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager-wrap">
        <el-pagination
          :current-page="pagination.currentPage"
          :page-size="pagination.pageSize"
          :page-sizes="[6, 8, 10]"
          :total="pagination.total"
          @current-change="handleCurrentChange"
          @size-change="handleSizeChange"
          layout="total, sizes, prev, pager, next, jumper"
        />
      </div>
    </el-card>

    <!-- 发布/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑公告' : '发布公告'"
      width="620px"
      align-center
      class="noti-dialog"
      :close-on-click-modal="false"
    >
      <div class="dialog-body">
        <el-form :model="form" :rules="rules" ref="formRef" label-width="90px">
          <el-form-item label="标题" prop="title">
            <el-input v-model="form.title" maxlength="200" show-word-limit placeholder="请输入公告标题" />
          </el-form-item>
          <el-form-item label="正文" prop="content">
            <el-input
              v-model="form.content"
              type="textarea"
              :rows="6"
              maxlength="2000"
              show-word-limit
              placeholder="请输入公告正文"
            />
          </el-form-item>

          <!-- 附件上传 -->
          <el-form-item label="附件">
            <div class="upload-card">
              <el-upload
                ref="uploadRef"
                drag
                action="#"
                :auto-upload="false"
                :limit="1"
                :file-list="fileList"
                :on-change="handleFileChange"
                :on-remove="handleFileRemove"
                :on-exceed="handleExceed"
                accept=".pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.jpg,.jpeg,.png,.gif,.zip,.rar"
              >
                <el-icon class="upload-icon" :size="40"><Upload /></el-icon>
                <div class="upload-text">拖拽文件到此处，或 <em>点击上传</em></div>
                <template #tip>
                  <div class="upload-tip">支持 PDF / Word / Excel / PPT / 图片 / 压缩包，单个文件不超过 10MB</div>
                </template>
              </el-upload>
              <div v-if="!fileList.length && !isEdit" class="upload-empty">未选择附件（可选）</div>
            </div>
          </el-form-item>

          <el-form-item label="置顶">
            <el-switch v-model="form.is_top" />
            <span class="switch-tip">置顶公告将排在列表最前</span>
          </el-form-item>
          <el-form-item label="紧急">
            <el-switch v-model="form.is_urgent" />
            <span class="switch-tip">紧急公告在员工端高亮提醒</span>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :icon="Check" @click="submit">确定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Bell, Promotion, Search, Refresh, Check, Upload, Document, Paperclip } from '@element-plus/icons-vue'
import axios from 'axios'

const loading = ref(false)
const tableData = ref<any[]>([])
const keyword = ref('')
const pagination = reactive({ currentPage: 1, pageSize: 8, total: 0 })

const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref<any>(null)
const uploadRef = ref<any>(null)
const editId = ref('')

const form = reactive({
  title: '',
  content: '',
  is_top: false,
  is_urgent: false
})

const fileList = ref<any[]>([])

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }]
}

const loadList = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/admin/notification', {
      params: {
        currentPage: pagination.currentPage,
        pageSize: pagination.pageSize,
        keyword: keyword.value
      }
    })
    if (res.data?.code === 200) {
      tableData.value = res.data.data || []
      pagination.total = res.data.total || 0
    } else {
      ElMessage.error(res.data?.message || '获取通知失败')
    }
  } catch (e) {
    console.error(e)
    ElMessage.error('获取通知失败')
  } finally {
    loading.value = false
  }
}

const handleSizeChange = (size: number) => {
  pagination.pageSize = size
  pagination.currentPage = 1
  loadList()
}
const handleCurrentChange = (page: number) => {
  pagination.currentPage = page
  loadList()
}

const resetForm = () => {
  form.title = ''
  form.content = ''
  form.is_top = false
  form.is_urgent = false
  editId.value = ''
  fileList.value = []
}

const getFileName = (url?: string) => {
  if (!url) return '附件'
  const idx = url.lastIndexOf('/')
  return idx >= 0 ? decodeURIComponent(url.substring(idx + 1)) : url
}

const openCreate = () => {
  isEdit.value = false
  resetForm()
  dialogVisible.value = true
}

const openEdit = (row: any) => {
  isEdit.value = true
  editId.value = row.id
  form.title = row.title
  form.content = row.content || ''
  form.is_top = row.is_top === 1
  form.is_urgent = row.is_urgent === 1
  fileList.value = row.attachment
    ? [{ name: getFileName(row.attachment), url: row.attachment, status: 'success' }]
    : []
  dialogVisible.value = true
}

const handleFileChange = (file: any, files: any[]) => {
  const raw = file.raw
  if (raw && raw.size > 10 * 1024 * 1024) {
    ElMessage.warning('文件大小不能超过 10MB')
    fileList.value = files.filter((f) => f.uid !== file.uid)
    return
  }
  fileList.value = files.slice(-1)
}

const handleFileRemove = () => {
  fileList.value = []
}

const handleExceed = () => {
  ElMessage.warning('最多上传 1 个附件，请先移除当前附件')
}

const submit = async () => {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  const data = new FormData()
  data.append('title', form.title)
  data.append('content', form.content)
  data.append('is_top', form.is_top ? '1' : '0')
  data.append('is_urgent', form.is_urgent ? '1' : '0')

  const rawFile = fileList.value[0]?.raw
  if (rawFile) {
    data.append('attachment', rawFile)
  } else if (isEdit.value && !fileList.value.length) {
    // 编辑时移除了原有附件，通知后端清空
    data.append('clearAttachment', '1')
  }

  try {
    const url = isEdit.value
      ? `/api/v1/admin/notification/${editId.value}`
      : '/api/v1/admin/notification'
    const method = isEdit.value ? 'put' : 'post'
    const res = await axios[method](url, data, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.data?.code === 200) {
      ElMessage.success(isEdit.value ? '更新成功' : '发布成功')
      dialogVisible.value = false
      loadList()
    } else {
      ElMessage.error(res.data?.message || '操作失败')
    }
  } catch (e) {
    console.error(e)
    ElMessage.error('操作失败')
  }
}

const toggleTop = async (row: any) => {
  try {
    const res = await axios.put(`/api/v1/admin/notification/${row.id}/top`, null, {
      params: { is_top: row.is_top === 1 ? 0 : 1 }
    })
    if (res.data?.code === 200) {
      ElMessage.success(row.is_top === 1 ? '已取消置顶' : '已置顶')
      loadList()
    } else {
      ElMessage.error(res.data?.message || '操作失败')
    }
  } catch (e) {
    console.error(e)
    ElMessage.error('操作失败')
  }
}

const remove = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确认删除公告「${row.title}」？`, '删除确认', { type: 'warning' })
    const res = await axios.delete(`/api/v1/admin/notification/${row.id}`)
    if (res.data?.code === 200) {
      ElMessage.success('删除成功')
      loadList()
    } else {
      ElMessage.error(res.data?.message || '删除失败')
    }
  } catch (e: any) {
    if (e !== 'cancel') {
      console.error(e)
      ElMessage.error('删除失败')
    }
  }
}

const openAttachment = (url: string) => {
  window.open(url, '_blank')
}

onMounted(loadList)
</script>

<style scoped>
.notification-manage {
  padding: 24px 28px;
  min-height: 100%;
}

/* 顶部标题 */
.page-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 18px;
  padding: 20px 26px;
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
.header-text { line-height: 1.3; flex: 1; }
.page-title { margin: 0; font-size: 22px; font-weight: 700; letter-spacing: 1px; }
.page-subtitle { margin: 4px 0 0; font-size: 13px; opacity: 0.92; }
.publish-btn { background: #fff; color: #5b8def; border: none; font-weight: 600; }

/* 工具栏 */
.toolbar-card {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  padding: 14px 18px;
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.05);
}

/* 表格卡片 */
.table-card { border-radius: 16px; border: none; }
.noti-table { border-radius: 12px; overflow: hidden; }
.title-cell { display: flex; align-items: center; gap: 8px; }
.title-text { font-weight: 600; color: #303133; }
.attach-icon { color: #909399; }
.muted { color: #c0c4cc; }

.pager-wrap { display: flex; justify-content: flex-end; margin-top: 16px; }

/* 弹窗 */
:deep(.noti-dialog .el-dialog__header) {
  margin-right: 0;
  padding: 18px 24px;
  background: linear-gradient(120deg, #5b8def 0%, #7c5cff 100%);
}
:deep(.noti-dialog .el-dialog__title) {
  color: #fff;
  font-weight: 700;
  letter-spacing: 1px;
}
:deep(.noti-dialog .el-dialog__headerbtn .el-dialog__close) {
  color: #fff;
}
:deep(.noti-dialog .el-dialog__body) {
  padding: 24px;
}
.dialog-body { background: #fff; border-radius: 12px; }

/* 上传卡片 */
.upload-card {
  width: 100%;
  padding: 16px;
  border-radius: 14px;
  background: linear-gradient(135deg, #f8fbff 0%, #f4f6ff 100%);
  border: 1px dashed #b8c9ff;
  transition: border-color 0.2s, box-shadow 0.2s;
}
.upload-card:hover {
  border-color: #7c5cff;
  box-shadow: 0 6px 18px rgba(124, 92, 255, 0.12);
}
.upload-card :deep(.el-upload) { width: 100%; }
.upload-card :deep(.el-upload-dragger) {
  width: 100%;
  height: 140px;
  background: transparent;
  border: none;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}
.upload-icon { color: #7c5cff; margin-bottom: 8px; }
.upload-text { color: #606266; font-size: 14px; }
.upload-text em { color: #5b8def; font-style: normal; font-weight: 600; }
.upload-tip { color: #909399; font-size: 12px; margin-top: 8px; text-align: center; }
.upload-empty { color: #c0c4cc; font-size: 13px; text-align: center; margin-top: 8px; }

.switch-tip { margin-left: 12px; color: #909399; font-size: 12px; }
.dialog-footer { display: flex; justify-content: flex-end; gap: 10px; }
</style>
