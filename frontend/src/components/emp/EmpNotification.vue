<template>
  <div class="emp-notification oa-bg">
    <!-- 顶部标题区 -->
    <header class="page-header">
      <div class="header-icon"><el-icon :size="26"><Bell /></el-icon></div>
      <div class="header-text">
        <h1 class="page-title">通知公告</h1>
        <p class="page-subtitle">公司最新通知与公告，点击查看详情并自动标记为已读</p>
      </div>
    </header>

    <!-- 工具栏 -->
    <div class="toolbar-card">
      <el-radio-group v-model="onlyUnread" @change="applyFilter">
        <el-radio-button :label="false">全部</el-radio-button>
        <el-radio-button :label="true">未读</el-radio-button>
      </el-radio-group>
      <div class="toolbar-right">
        <el-badge :value="unreadCount" :max="99" :hidden="unreadCount === 0" type="danger">
          <span class="unread-tip">未读 {{ unreadCount }}</span>
        </el-badge>
        <el-button type="primary" plain :icon="Check" @click="markAll">全部已读</el-button>
        <el-button text type="primary" :icon="Refresh" @click="loadList">刷新</el-button>
      </div>
    </div>

    <!-- 通知列表 -->
    <div v-loading="loading" class="noti-list">
      <el-empty v-if="displayList.length === 0" description="暂无通知" :image-size="120" />
      <div
        v-for="item in displayList"
        :key="item.id"
        class="noti-card"
        :class="{ unread: !item.read, urgent: item.is_urgent === 1 }"
        @click="openDetail(item)"
      >
        <div class="noti-dot" :class="{ on: !item.read }"></div>
        <div class="noti-body">
          <div class="noti-title-row">
            <span class="noti-title">{{ item.title }}</span>
            <el-icon v-if="item.attachment" class="attach-icon" :size="14"><Paperclip /></el-icon>
            <el-tag v-if="item.is_top === 1" size="small" type="warning" effect="dark">置顶</el-tag>
            <el-tag v-if="item.is_urgent === 1" size="small" type="danger" effect="dark">紧急</el-tag>
          </div>
          <div class="noti-content">{{ item.content || '（无正文）' }}</div>
          <div class="noti-meta">
            <el-icon><User /></el-icon>
            <span>{{ item.publisher || '系统' }}</span>
            <span class="dot">·</span>
            <span>{{ item.create_time }}</span>
          </div>
        </div>
        <el-icon class="noti-arrow"><ArrowRight /></el-icon>
      </div>
    </div>

    <!-- 详情弹窗 -->
    <el-dialog
      v-model="detailVisible"
      title=" "
      width="620px"
      align-center
      class="noti-dialog"
      :close-on-click-modal="false"
    >
      <div v-if="current" class="detail-card">
        <div class="detail-header">
          <div class="detail-title-row">
            <h2 class="detail-title">{{ current.title }}</h2>
            <el-tag v-if="current.is_top === 1" size="small" type="warning" effect="dark">置顶</el-tag>
            <el-tag v-if="current.is_urgent === 1" size="small" type="danger" effect="dark">紧急</el-tag>
          </div>
          <div class="detail-sub">
            <span class="detail-pub"><el-icon><User /></el-icon> {{ current.publisher || '系统' }}</span>
            <span class="detail-time">{{ current.create_time }}</span>
          </div>
        </div>

        <div class="detail-divider" />

        <div class="detail-content">
          {{ current.content || '（无正文）' }}
        </div>

        <!-- 附件 -->
        <div v-if="current.attachment" class="detail-attachment">
          <div class="attach-label"><el-icon><Document /></el-icon> 附件</div>
          <div class="attach-card" @click="openAttachment(current.attachment)">
            <el-icon class="attach-file-icon" :size="28"><Document /></el-icon>
            <div class="attach-info">
              <div class="attach-name">{{ getFileName(current.attachment) }}</div>
              <div class="attach-tip">点击打开或下载</div>
            </div>
            <el-button text type="primary" :icon="Download">打开</el-button>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Bell, Check, Refresh, User, ArrowRight, Document, Download, Paperclip } from '@element-plus/icons-vue'
import axios from 'axios'
import { useNotificationStore } from '../../stores/notification'

const notiStore = useNotificationStore()
const loading = ref(false)
const list = ref<any[]>([])
const onlyUnread = ref(false)
const detailVisible = ref(false)
const current = ref<any>(null)

const unreadCount = computed(() => notiStore.unreadCount)
const displayList = computed(() =>
  onlyUnread.value ? list.value.filter((n) => !n.read) : list.value
)

let timer: any = null

const loadList = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/employee/notification')
    if (res.data?.code === 200) {
      list.value = res.data.data || []
      await notiStore.refresh()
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

const applyFilter = () => { /* 仅前端过滤，无需请求 */ }

const openDetail = async (item: any) => {
  current.value = item
  detailVisible.value = true
  if (!item.read) {
    try {
      await axios.post(`/api/v1/employee/notification/${item.id}/read`)
      item.read = true
      // 标记已读接口成功后再刷新未读数，红点即时更新
      await notiStore.refresh()
    } catch (e) {
      console.error(e)
    }
  }
}

const getFileName = (url?: string) => {
  if (!url) return '附件'
  const idx = url.lastIndexOf('/')
  return idx >= 0 ? decodeURIComponent(url.substring(idx + 1)) : url
}

const openAttachment = (url: string) => {
  window.open(url, '_blank')
}

const markAll = async () => {
  try {
    const res = await axios.post('/api/v1/employee/notification/read-all')
    if (res.data?.code === 200) {
      list.value.forEach((n) => (n.read = true))
      await notiStore.refresh()
      ElMessage.success('已全部标记为已读')
    } else {
      ElMessage.error(res.data?.message || '操作失败')
    }
  } catch (e) {
    console.error(e)
    ElMessage.error('操作失败')
  }
}

onMounted(() => {
  loadList()
  timer = setInterval(loadList, 20000)
})
onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.emp-notification {
  padding: 24px 28px;
  min-height: 100%;
}

/* 顶部标题 */
.page-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 18px;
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

/* 工具栏 */
.toolbar-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
  padding: 14px 18px;
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.05);
}
.toolbar-right { display: flex; align-items: center; gap: 12px; }
.unread-tip { color: #909399; font-size: 13px; }

/* 列表 */
.noti-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 120px;
}
.noti-card {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 18px 20px;
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.05);
  cursor: pointer;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
  border-left: 4px solid transparent;
}
.noti-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 24px rgba(0, 0, 0, 0.1);
}
.noti-card.unread { border-left-color: #5b8def; background: linear-gradient(90deg, #f5f8ff 0%, #ffffff 60%); }
.noti-card.urgent { border-left-color: #f56c6c; }

.noti-dot {
  flex: 0 0 auto;
  width: 10px; height: 10px;
  margin-top: 6px;
  border-radius: 50%;
  background: #c0c4cc;
}
.noti-dot.on { background: #5b8def; box-shadow: 0 0 0 4px rgba(91, 141, 239, 0.18); }

.noti-body { flex: 1; min-width: 0; }
.noti-title-row { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; }
.noti-title { font-size: 16px; font-weight: 600; color: #303133; }
.attach-icon { color: #909399; }
.noti-content {
  color: #606266;
  font-size: 14px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.noti-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
  color: #909399;
  font-size: 12px;
}
.noti-meta .dot { opacity: 0.6; }
.noti-arrow { color: #c0c4cc; margin-top: 4px; }

:deep(.noti-dialog .el-dialog__header) {
  margin-right: 0;
  padding: 0;
  background: transparent;
}
:deep(.noti-dialog .el-dialog__headerbtn) { top: 16px; right: 18px; z-index: 10; }
:deep(.noti-dialog .el-dialog__headerbtn .el-dialog__close) { color: #909399; }
:deep(.noti-dialog .el-dialog__headerbtn .el-dialog__close:hover) { color: #5b8def; }
:deep(.noti-dialog .el-dialog__body) { padding: 0; }
:deep(.noti-dialog .el-dialog__footer) { padding: 16px 24px; }

/* 详情卡片 */
.detail-card {
  padding: 24px;
  border-radius: 16px;
  background: #fff;
}
.detail-header {
  padding-bottom: 16px;
}
.detail-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}
.detail-title {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: #1f2937;
  letter-spacing: 0.5px;
}
.detail-sub {
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #909399;
  font-size: 13px;
}
.detail-pub { display: flex; align-items: center; gap: 5px; }
.detail-time { font-family: 'Courier New', monospace; }

.detail-divider {
  height: 1px;
  background: linear-gradient(90deg, transparent, #d9e4ff, transparent);
  margin: 0 0 18px;
}

.detail-content {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.9;
  color: #4b5563;
  font-size: 15px;
  max-height: 42vh;
  overflow-y: auto;
  padding-right: 6px;
}

/* 附件 */
.detail-attachment { margin-top: 22px; }
.attach-label {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 600;
  color: #606266;
  margin-bottom: 10px;
}
.attach-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 16px;
  border-radius: 12px;
  background: linear-gradient(135deg, #f4f8ff 0%, #f7f5ff 100%);
  border: 1px dashed #b8c9ff;
  cursor: pointer;
  transition: transform 0.18s, box-shadow 0.18s, border-color 0.18s;
}
.attach-card:hover {
  transform: translateY(-2px);
  border-color: #7c5cff;
  box-shadow: 0 8px 22px rgba(124, 92, 255, 0.15);
}
.attach-file-icon { color: #7c5cff; }
.attach-info { flex: 1; min-width: 0; }
.attach-name {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.attach-tip { font-size: 12px; color: #909399; margin-top: 2px; }
</style>
