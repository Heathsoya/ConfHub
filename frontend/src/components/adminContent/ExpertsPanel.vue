<template>
  <div>
    <div class="panel-toolbar">
      <el-button type="primary" @click="openCreate">新增专家</el-button>
      <span class="hint">带“账号专家”标记的记录在 /admin/experts 开户生成，这里只编辑展示内容，不能删除或改类型。</span>
    </div>
    <el-table v-loading="loading" :data="rows" border>
      <el-table-column label="姓名" width="120">
        <template #default="{ row }">
          {{ row.name }}
          <el-tag v-if="isAccountExpert(row)" size="small" type="warning">账号专家</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="类型" width="140">
        <template #default="{ row }">{{ publicLabel(row.expertType) }}</template>
      </el-table-column>
      <el-table-column prop="workUnit" label="工作单位" min-width="180" />
      <el-table-column label="照片" width="90">
        <template #default="{ row }">
          <el-avatar v-if="row.photoUrl" :size="36" :src="row.photoUrl" />
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column prop="displayOrder" label="排序" width="80" align="center" />
      <el-table-column label="操作" width="140">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-tooltip v-if="isAccountExpert(row)" content="账号专家请先处理账号，不能在内容页删除">
            <span><el-button link type="danger" disabled>删除</el-button></span>
          </el-tooltip>
          <el-button v-else link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑专家' : '新增专家'" width="640px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" maxlength="100" />
        </el-form-item>
        <el-form-item label="类型" prop="expertType">
          <el-select v-model="form.expertType" :disabled="editingAccountExpert" style="width: 100%">
            <el-option label="会议主席" value="CHAIR" />
            <el-option label="程序委员会委员" value="COMMITTEE" />
            <el-option label="主题报告专家" value="KEYNOTE" />
          </el-select>
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="性别">
              <el-select v-model="form.gender" clearable placeholder="可不填" style="width: 100%">
                <el-option label="男" value="MALE" />
                <el-option label="女" value="FEMALE" />
                <el-option label="其他" value="OTHER" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="工作单位">
              <el-input v-model="form.workUnit" maxlength="200" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="通讯地址">
              <el-input v-model="form.address" maxlength="300" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="邮编">
              <el-input v-model="form.postalCode" maxlength="20" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="个人主页">
          <el-input v-model="form.personalWebsite" maxlength="300" placeholder="https://" />
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="form.bio" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.displayOrder" :min="0" />
        </el-form-item>
        <el-form-item label="照片">
          <ContentFileField
            :key="fileKey"
            v-model="file"
            accept=".jpg,.jpeg,.png"
            tip="jpg/png，≤5MB；不选则保留原照片"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listExperts } from '../../api/admin'
import {
  createContentExpert,
  deleteContentExpert,
  listContentExperts,
  updateContentExpert
} from '../../api/adminContent'
import { publicLabel } from '../../utils/publicLabels'
import ContentFileField from '../ContentFileField.vue'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const accountIds = ref(new Set())
const dialogVisible = ref(false)
const editingId = ref(null)
const editingAccountExpert = ref(false)
const formRef = ref()
const file = ref(null)
const fileKey = ref(0)
const form = reactive(emptyForm())

const rules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  expertType: [{ required: true, message: '请选择类型', trigger: 'change' }]
}

function emptyForm() {
  return {
    name: '',
    expertType: 'COMMITTEE',
    gender: '',
    workUnit: '',
    address: '',
    postalCode: '',
    personalWebsite: '',
    bio: '',
    displayOrder: 0
  }
}

// 内容专家列表和“报告专家开户”列表取交集：交集内的行带 user_id，
// 由 /admin/experts 管理账号；内容页只允许改展示字段。
function isAccountExpert(row) {
  return accountIds.value.has(row.id)
}

async function load() {
  loading.value = true
  try {
    const [contentRes, accountRes] = await Promise.all([listContentExperts(), listExperts()])
    rows.value = contentRes.data || []
    accountIds.value = new Set((accountRes.data || []).map((item) => item.expertId))
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

function resetFile() {
  file.value = null
  fileKey.value += 1
}

function openCreate() {
  editingId.value = null
  editingAccountExpert.value = false
  Object.assign(form, emptyForm())
  resetFile()
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

function openEdit(row) {
  editingId.value = row.id
  editingAccountExpert.value = isAccountExpert(row)
  Object.assign(form, {
    name: row.name || '',
    expertType: row.expertType || 'COMMITTEE',
    gender: row.gender || '',
    workUnit: row.workUnit || '',
    address: row.address || '',
    postalCode: row.postalCode || '',
    personalWebsite: row.personalWebsite || '',
    bio: row.bio || '',
    displayOrder: row.displayOrder ?? 0
  })
  resetFile()
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  // 账号专家的类型由开户流程决定，提交时强制 KEYNOTE
  const payload = { ...form, expertType: editingAccountExpert.value ? 'KEYNOTE' : form.expertType }
  saving.value = true
  try {
    if (editingId.value) {
      await updateContentExpert(editingId.value, payload, file.value)
    } else {
      await createContentExpert(payload, file.value)
    }
    ElMessage.success('已保存')
    dialogVisible.value = false
    await load()
  } catch {
    // 全局拦截器已提示错误
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除专家「${row.name}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteContentExpert(row.id)
    ElMessage.success('已删除')
    await load()
  } catch {
    // 全局拦截器已提示错误
  }
}

onMounted(load)
</script>

<style scoped>
.panel-toolbar {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 12px;
}
.hint {
  color: #909399;
  font-size: 12px;
}
.muted {
  color: #c0c4cc;
  font-size: 13px;
}
</style>
