<template>
  <div class="reimburse-manage oa-bg">
    <!-- 顶部标题区 -->
    <header class="page-header">
      <div class="header-icon"><el-icon :size="26"><Money /></el-icon></div>
      <div class="header-text">
        <h1 class="page-title">💰 报销审批</h1>
        <p class="page-subtitle">审核员工报销单，查看发票附件并给出审批结果</p>
      </div>
    </header>

    <!-- 工具栏 -->
    <div class="toolbar-card">
      <el-radio-group v-model="filterStatus" @change="loadList">
        <el-radio-button label="">全部</el-radio-button>
        <el-radio-button label="待审批">待审批</el-radio-button>
        <el-radio-button label="已批准">已批准</el-radio-button>
        <el-radio-button label="已拒绝">已拒绝</el-radio-button>
      </el-radio-group>
      <el-button class="refresh-btn" text type="primary" :icon="Refresh" @click="loadList">刷新</el-button>
    </div>

    <!-- 数据表格 -->
    <el-card class="table-card" shadow="hover">
      <el-table :data="tableData" v-loading="loading" border stripe class="reimburse-table">
        <el-table-column type="index" label="#" width="55" align="center" />
        <el-table-column prop="apply_time" label="申请时间" min-width="160" align="center" />
        <el-table-column prop="name" label="申请人" min-width="110" align="center" />
        <el-table-column prop="dept_name" label="部门" min-width="110" align="center" />
        <el-table-column prop="type" label="报销类型" min-width="110" align="center">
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
        <el-table-column prop="status" label="状态" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发票" min-width="110" align="center">
          <template #default="{ row }">
            <el-button v-if="row.invoice" link type="primary" :icon="Paperclip" @click="preview(row.invoice)">查看</el-button>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="180" align="center" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === '待审批'">
              <el-button size="small" type="success" @click="approve(row.id)">同意</el-button>
              <el-button size="small" type="danger" @click="openReject(row.id)">拒绝</el-button>
            </template>
            <span v-else class="muted">已审批</span>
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

    <!-- 拒绝原因 -->
    <el-dialog v-model="rejectVisible" title="拒绝原因" width="420px" align-center>
      <el-input v-model="rejectRemark" type="textarea" :rows="3" placeholder="请输入拒绝原因/备注" />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmReject">确认拒绝</el-button>
      </template>
    </el-dialog>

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
import { ElMessage, ElMessageBox } from 'element-plus'
import { Money, Refresh, Paperclip, Document, Download } from '@element-plus/icons-vue'
import axios from 'axios'

const loading = ref(false)
const tableData = ref<any[]>([])
const filterStatus = ref('')
const pagination = reactive({ currentPage: 1, pageSize: 8, total: 0 })

const rejectVisible = ref(false)
const rejectId = ref('')
const rejectRemark = ref('')
const previewVisible = ref(false)
const previewUrl = ref('')

const previewName = computed(() => {
  const parts = (previewUrl.value || '').split('/')
  return parts[parts.length - 1] || '附件'
})

const formatMoney = (val: any) => {
  const n = Number(val)
  if (isNaN(n)) return '¥0.00'
  return '¥' + n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const loadList = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/admin/reimburse', {
      params: {
        currentPage: pagination.currentPage,
        pageSize: pagination.pageSize,
        status: filterStatus.value
      }
    })
    if (res.data?.code === 200) {
      tableData.value = res.data.data || []
      pagination.total = res.data.total || 0
    } else {
      ElMessage.error(res.data?.message || '获取报销记录失败')
    }
  } catch (e) {
    console.error(e)
    ElMessage.error('获取报销记录失败')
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

const approve = async (id: string) => {
  try {
    await ElMessageBox.confirm('确认同意该报销申请？', '审批确认', { type: 'warning' })
    const res = await axios.put(`/api/v1/admin/reimburse/${id}/approve`)
    if (res.data?.code === 200) {
      ElMessage.success('审批通过')
      loadList()
    } else {
      ElMessage.error(res.data?.message || '操作失败')
    }
  } catch (e: any) {
    if (e !== 'cancel') {
      console.error(e)
      ElMessage.error('操作失败')
    }
  }
}

const openReject = (id: string) => {
  rejectId.value = id
  rejectRemark.value = ''
  rejectVisible.value = true
}

const confirmReject = async () => {
  try {
    const res = await axios.put(`/api/v1/admin/reimburse/${rejectId.value}/reject`, { remark: rejectRemark.value })
    if (res.data?.code === 200) {
      ElMessage.success('已拒绝')
      rejectVisible.value = false
      loadList()
    } else {
      ElMessage.error(res.data?.message || '操作失败')
    }
  } catch (e) {
    console.error(e)
    ElMessage.error('操作失败')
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
.reimburse-manage {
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

/* 表格卡片 */
.table-card { border-radius: 16px; border: none; }
.reimburse-table { border-radius: 12px; overflow: hidden; }
.amount-text { font-weight: 600; color: #0ba360; }
.muted { color: #c0c4cc; }

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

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
