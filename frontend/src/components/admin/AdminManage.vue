<template>
  <div class="admin-manage oa-bg">
    <div class="admin-header">
      <b class="page-title">🛡️ 管理员管理</b>
      <div class="page-actions">
        <el-input v-model="keyword" placeholder="搜索账号" clearable style="width: 200px" @keyup.enter="loadAdmins" />
        <el-button @click="loadAdmins">查询</el-button>
        <el-button @click="showAddDialog" type="primary" v-permission="'admin:add'">新增管理员</el-button>
      </div>
    </div>

    <el-table :data="tableData" v-loading="loading">
      <el-table-column label="ID" prop="id" width="80" align="center" />
      <el-table-column label="账号" prop="name" min-width="120" align="center" />
      <el-table-column label="手机号" prop="phone" min-width="130" align="center" />
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">
            {{ row.status === 1 ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="角色" min-width="200" align="center">
        <template #default="{ row }">
          <el-tag v-for="rc in (row.roles || [])" :key="rc" :type="rc === 'super_admin' ? 'danger' : 'info'" size="small" class="role-tag">
            {{ roleName(rc) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" min-width="220" align="center">
        <template #default="{ row }">
          <el-button size="small" type="warning" @click="showEditDialog(row)" v-permission="'admin:edit'">编辑</el-button>
          <el-button
            size="small"
            :type="row.status === 1 ? 'info' : 'success'"
            @click="toggleStatus(row)"
            v-permission="'admin:edit'"
          >{{ row.status === 1 ? '禁用' : '启用' }}</el-button>
          <el-button size="small" type="danger" @click="deleteAdmin(row)" v-permission="'admin:delete'">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      :current-page="pagination.currentPage"
      :page-size="pagination.pageSize"
      :page-sizes="[5, 10, 20]"
      :total="pagination.total"
      @current-change="handleCurrentChange"
      @size-change="handleSizeChange"
      layout="total, sizes, prev, pager, next, jumper"
      style="margin-top: 20px"
    />

    <!-- 新增/编辑管理员对话框 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑管理员' : '新增管理员'" width="500px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="90px">
        <el-form-item label="账号" prop="name">
          <el-input v-model="form.name" :disabled="isEdit" />
        </el-form-item>
        <el-form-item :label="isEdit ? '重置密码' : '密码'" prop="pwd">
          <el-input v-model="form.pwd" type="password" :placeholder="isEdit ? '留空则不修改' : '请输入密码'" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="分配角色">
          <el-checkbox-group v-model="form.roles">
            <el-checkbox v-for="r in roleOptions" :key="r.roleCode" :value="r.roleCode" :label="r.roleCode">
              {{ r.roleName }}
            </el-checkbox>
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import axios from 'axios'

const loading = ref(false)
const submitting = ref(false)
const keyword = ref('')
const tableData = ref<any[]>([])
const roleOptions = ref<any[]>([])
const dialogVisible = ref(false)
const isEdit = ref(false)
const currentId = ref<number | null>(null)
const formRef = ref<FormInstance>()

const form = reactive({
  name: '',
  pwd: '',
  phone: '',
  status: 1,
  roles: [] as string[]
})

const rules = {
  name: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  pwd: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const pagination = reactive({ currentPage: 1, pageSize: 10, total: 0 })

const roleName = (code: string) => {
  const r = roleOptions.value.find(x => x.roleCode === code)
  return r ? r.roleName : code
}

const loadRoles = async () => {
  const res = await axios.get('/api/v1/admin/roles')
  roleOptions.value = res.data?.data || []
}

const loadAdmins = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/admin/admins', {
      params: { keyword: keyword.value || undefined, currentPage: pagination.currentPage, pageSize: pagination.pageSize }
    })
    if (res.data?.data) {
      tableData.value = res.data.data
      pagination.total = res.data.total || 0
    } else {
      ElMessage.error('获取管理员列表失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '获取管理员列表失败')
  } finally {
    loading.value = false
  }
}

const handleSizeChange = (size: number) => { pagination.pageSize = size; loadAdmins() }
const handleCurrentChange = (page: number) => { pagination.currentPage = page; loadAdmins() }

const showAddDialog = () => {
  isEdit.value = false
  currentId.value = null
  Object.assign(form, { name: '', pwd: '', phone: '', status: 1, roles: [] })
  formRef.value?.clearValidate?.()
  dialogVisible.value = true
}

const showEditDialog = async (row: any) => {
  isEdit.value = true
  currentId.value = row.id
  Object.assign(form, { name: row.name, pwd: '', phone: row.phone, status: row.status ?? 1, roles: row.roles || [] })
  dialogVisible.value = true
}

const submit = async () => {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
    submitting.value = true
    if (isEdit.value && currentId.value != null) {
      await axios.put(`/api/v1/admin/admins/${currentId.value}`, { ...form })
      ElMessage.success('更新成功')
    } else {
      await axios.post('/api/v1/admin/admins', { ...form })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await loadAdmins()
  } catch (e: any) {
    if (e?.response) ElMessage.error(e.response.data?.message || '操作失败')
  } finally {
    submitting.value = false
  }
}

const toggleStatus = async (row: any) => {
  const next = row.status === 1 ? 0 : 1
  try {
    await axios.put(`/api/v1/admin/admins/${row.id}/status`, { status: next })
    ElMessage.success(next === 1 ? '已启用' : '已禁用')
    await loadAdmins()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  }
}

const deleteAdmin = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定删除管理员「${row.name}」吗？`, '删除确认', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    await axios.delete(`/api/v1/admin/admins/${row.id}`)
    ElMessage.success('删除成功')
    await loadAdmins()
  } catch (e: any) {
    if (e !== 'cancel') ElMessage.error(e?.response?.data?.message || '删除失败')
  }
}

onMounted(async () => {
  await loadRoles()
  await loadAdmins()
})
</script>

<style scoped>
.admin-manage { padding: 20px; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.page-title { color: #fff; font-size: 20px; }
.page-actions { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.role-tag { margin: 2px; }
</style>
