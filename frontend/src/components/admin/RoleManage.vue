<template>
  <div class="role-manage oa-bg">
    <header class="admin-header">
      <h1 class="page-title">🔐 角色权限管理</h1>
    </header>
    <el-row :gutter="20">
      <!-- 左侧角色列表 -->
      <el-col :span="7">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>角色列表</span>
              <el-button size="small" type="primary" @click="showAddDialog" v-permission="'role:add'">新增</el-button>
            </div>
          </template>
          <el-menu :default-active="String(selectedRoleId)" @select="handleRoleSelect">
            <el-menu-item v-for="role in roleList" :key="role.roleId" :index="String(role.roleId)">
              <span>{{ role.roleName }}</span>
              <el-tag v-if="role.roleCode === 'super_admin'" size="small" type="danger" class="role-tag">系统</el-tag>
            </el-menu-item>
          </el-menu>
        </el-card>
      </el-col>

      <!-- 右侧权限配置 -->
      <el-col :span="17">
        <el-card v-if="currentRole">
          <template #header>
            <div class="card-header">
              <span>权限配置 — {{ currentRole.roleName }}</span>
              <div>
                <el-button type="primary" @click="saveRolePermissions" :loading="saving" v-permission="'role:perm'" v-if="currentRole.roleCode !== 'super_admin'">保存</el-button>
                <el-button type="danger" @click="deleteRole" v-permission="'role:delete'" v-if="currentRole.roleCode !== 'super_admin'">删除角色</el-button>
              </div>
            </div>
          </template>

          <el-form :model="roleForm" label-width="100px">
            <el-form-item label="角色名称">
              <el-input v-model="roleForm.roleName" :disabled="currentRole.roleCode === 'super_admin'" />
            </el-form-item>
            <el-form-item label="角色编码">
              <el-input v-model="roleForm.roleCode" disabled />
            </el-form-item>
            <el-form-item label="描述">
              <el-input v-model="roleForm.description" type="textarea" :disabled="currentRole.roleCode === 'super_admin'" />
            </el-form-item>
          </el-form>

          <el-divider />
          <h4>权限分配</h4>
          <div :style="{ pointerEvents: treeDisabled ? 'none' : 'auto', opacity: treeDisabled ? 0.6 : 1 }">
            <el-tree
              ref="treeRef"
              :data="permTree"
              show-checkbox
              node-key="permCode"
              :default-expanded-keys="allCodes"
              :default-checked-keys="checkedKeys"
              :props="{ label: 'permName', children: 'children' }"
            />
          </div>
          <el-alert
            v-if="currentRole.roleCode === 'super_admin'"
            title="超级管理员拥有系统全部权限，不可更改"
            type="warning"
            :closable="false"
            style="margin-top: 12px"
          />
        </el-card>
        <el-card v-else>
          <el-empty description="请选择左侧角色进行配置" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 新增角色对话框 -->
    <el-dialog v-model="addDialogVisible" title="新增角色" width="500px">
      <el-form :model="addForm" :rules="roleRules" ref="addFormRef" label-width="100px">
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="addForm.roleName" placeholder="如：招聘专员" />
        </el-form-item>
        <el-form-item label="角色编码" prop="roleCode">
          <el-input v-model="addForm.roleCode" placeholder="如：recruit_admin" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="addForm.description" type="textarea" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitAddRole" :loading="adding">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, nextTick, computed } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import axios from 'axios'

const roleList = ref<any[]>([])
const permTree = ref<any[]>([])
const allCodes = ref<string[]>([])
const checkedKeys = ref<string[]>([])
const treeDisabled = ref(false)
const selectedRoleId = ref<number | null>(null)
const currentRole = ref<any>(null)
const saving = ref(false)
const adding = ref(false)
const treeRef = ref<any>(null)

const roleForm = reactive({ roleName: '', roleCode: '', description: '' })

const addDialogVisible = ref(false)
const addFormRef = ref<FormInstance>()
const addForm = reactive({ roleName: '', roleCode: '', description: '' })
const roleRules = {
  roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  roleCode: [{ required: true, message: '请输入角色编码', trigger: 'blur' }]
}

const flatCodes = (nodes: any[]): string[] => {
  let res: string[] = []
  for (const n of nodes) {
    res.push(n.permCode)
    if (n.children) res = res.concat(flatCodes(n.children))
  }
  return res
}

const loadRoles = async () => {
  const res = await axios.get('/api/v1/admin/roles')
  roleList.value = res.data?.data || []
}
const loadPermTree = async () => {
  const res = await axios.get('/api/v1/admin/permissions')
  permTree.value = res.data?.data || []
  allCodes.value = flatCodes(permTree.value)
}

const handleRoleSelect = async (id: string) => {
  const role = roleList.value.find(r => String(r.roleId) === id)
  if (!role) return
  selectedRoleId.value = role.roleId
  currentRole.value = role
  roleForm.roleName = role.roleName
  roleForm.roleCode = role.roleCode
  roleForm.description = role.description
  if (role.roleCode === 'super_admin') {
    treeDisabled.value = true
    checkedKeys.value = allCodes.value
  } else {
    treeDisabled.value = false
    const res = await axios.get(`/api/v1/admin/roles/${role.roleId}/permissions`)
    checkedKeys.value = res.data?.data || []
  }
  await nextTick()
  if (treeRef.value) treeRef.value.setCheckedKeys(checkedKeys.value)
}

const saveRolePermissions = async () => {
  if (!currentRole.value) return
  saving.value = true
  try {
    const keys = treeRef.value ? treeRef.value.getCheckedKeys() : checkedKeys.value
    await axios.put(`/api/v1/admin/roles/${currentRole.value.roleId}/permissions`, { permCodes: keys })
    ElMessage.success('保存成功')
    const res = await axios.get(`/api/v1/admin/roles/${currentRole.value.roleId}/permissions`)
    checkedKeys.value = res.data?.data || []
    if (treeRef.value) treeRef.value.setCheckedKeys(checkedKeys.value)
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

const deleteRole = async () => {
  if (!currentRole.value) return
  try {
    await ElMessageBox.confirm(`确定删除角色「${currentRole.value.roleName}」吗？`, '删除确认', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    await axios.delete(`/api/v1/admin/roles/${currentRole.value.roleId}`)
    ElMessage.success('删除成功')
    currentRole.value = null
    selectedRoleId.value = null
    await loadRoles()
  } catch (e: any) {
    if (e !== 'cancel') ElMessage.error(e?.response?.data?.message || '删除失败')
  }
}

const showAddDialog = () => {
  addForm.roleName = ''
  addForm.roleCode = ''
  addForm.description = ''
  addDialogVisible.value = true
}
const submitAddRole = async () => {
  if (!addFormRef.value) return
  try {
    await addFormRef.value.validate()
    adding.value = true
    await axios.post('/api/v1/admin/roles', { ...addForm })
    ElMessage.success('新增角色成功')
    addDialogVisible.value = false
    await loadRoles()
  } catch (e: any) {
    if (e?.response) ElMessage.error(e.response.data?.message || '新增失败')
  } finally {
    adding.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadRoles(), loadPermTree()])
  if (roleList.value.length > 0) {
    await handleRoleSelect(String(roleList.value[0].roleId))
  }
})
</script>

<style scoped>
.role-manage { padding: 20px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.role-tag { margin-left: 8px; }
h4 { margin: 0 0 12px; }
</style>
