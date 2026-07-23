<template>
  <div class="signed-list oa-bg">
    <header class="admin-header">
      <h1 class="page-title">✅ 已签到员工</h1>
      <div class="page-actions">
        <el-button @click="showToday" type="primary">查看今日</el-button>
      </div>
    </header>

    <el-table :data="tableData" v-loading="loading">
      <el-table-column label="日期" prop="signDate" min-width="200" align="center" />
      <el-table-column label="工号" prop="number" min-width="120" align="center" />
      <el-table-column label="姓名" prop="name" min-width="120" align="center" />
      <el-table-column label="部门" prop="dept_name" min-width="120" align="center" />
      <el-table-column label="签到状态" min-width="150" align="center">
        <template #default="{ row }">
          <el-tag effect="dark" :type="row.state === '已签到' ? 'success' : 'info'">{{ row.state }}</el-tag>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      :current-page="pagination.currentPage"
      :page-size="pagination.pageSize"
      :page-sizes="[6, 8, 10]"
      :total="pagination.total"
      @current-change="handleCurrentChange"
      @size-change="handleSizeChange"
      layout="total, sizes, prev, pager, next, jumper"
      style="margin-top: 20px"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'

const loading = ref(false)
const showTodayOnly = ref(false)
const tableData = ref<any[]>([])
const pagination = reactive({ currentPage: 1, pageSize: 8, total: 0 })

const fetchAll = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/admin/attendance/signed', {
      params: { currentPage: pagination.currentPage, pageSize: pagination.pageSize }
    })
    if (res.data?.data) {
      tableData.value = res.data.data
      pagination.total = res.data.total || 0
    } else {
      ElMessage.error('获取已签到记录失败')
    }
  } catch (e) {
    console.error(e)
    ElMessage.error('获取已签到记录失败')
  } finally {
    loading.value = false
  }
}

const fetchToday = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/admin/attendance/today/signed', {
      params: { currentPage: pagination.currentPage, pageSize: pagination.pageSize }
    })
    if (res.data?.data) {
      tableData.value = res.data.data
      pagination.total = res.data.total || 0
    } else {
      ElMessage.error('获取今日已签到记录失败')
    }
  } catch (e) {
    console.error(e)
    ElMessage.error('获取今日已签到记录失败')
  } finally {
    loading.value = false
  }
}

const handleSizeChange = (size: number) => {
  pagination.pageSize = size
  showTodayOnly.value ? fetchToday() : fetchAll()
}
const handleCurrentChange = (page: number) => {
  pagination.currentPage = page
  showTodayOnly.value ? fetchToday() : fetchAll()
}
const showToday = () => {
  showTodayOnly.value = !showTodayOnly.value
  pagination.currentPage = 1
  showTodayOnly.value ? fetchToday() : fetchAll()
}

onMounted(fetchAll)
</script>

<style scoped>
.signed-list { padding: 20px; }
.page-title { color: #fff; font-size: 20px; margin-bottom: 20px; display: block; }
.toolbar { float: right; margin-bottom: 10px; }
</style>
