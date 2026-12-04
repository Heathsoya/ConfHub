<template>
  <div>
    <div class="panel-toolbar">
      <el-button type="primary" @click="openCreate">新增单位</el-button>
    </div>
    <el-table v-loading="loading" :data="rows" border>
      <el-table-column prop="name" label="单位名称" min-width="220" />
      <el-table-column label="类型" width="110">
        <template #default="{ row }">{{ publicLabel(row.organizerType) }}</template>
      </el-table-column>
      <el-table-column label="Logo" width="120">
        <template #default="{ row }">
          <img v-if="row.logoUrl" :src="row.logoUrl" class="logo-thumb" :alt="row.name" />
          <span v-else class="muted">未上传</span>
        </template>
      </el-table-column>
      <el-table-column label="网站" min-width="200">
        <template #default="{ row }">
          <el-link v-if="row.websiteUrl" type="primary" :href="row.websiteUrl" target="_blank">
            {{ row.websiteUrl }}
          </el-link>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column prop="displayOrder" label="排序" width="80" align="center" />
      <el-table-column label="操作" width="140">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑单位' : '新增单位'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="单位名称" prop="name">
          <el-input v-model="form.name" maxlength="200" />
        </el-form-item>
        <el-form-item label="类型" prop="organizerType">
          <el-select v-model="form.organizerType" style="width: 100%">
            <el-option label="主办单位" value="HOST" />
            <el-option label="协办单位" value="CO_ORGANIZER" />
          </el-select>
        </el-form-item>
        <el-form-item label="网站">
          <el-input v-model="form.websiteUrl" maxlength="500" placeholder="https://" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.displayOrder" :min="0" />
        </el-form-item>
        <el-form-item label="Logo">
          <ContentFileField
            :key="fileKey"
            v-model="file"
            accept=".jpg,.jpeg,.png,.svg"
            tip="jpg/png/svg，≤2MB；不选则保留原 Logo"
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
import {
  createOrganizer,
  deleteOrganizer,
  listOrganizers,
  updateOrganizer
} from '../../api/adminContent'
import { publicLabel } from '../../utils/publicLabels'
import ContentFileField from '../ContentFileField.vue'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()
const file = ref(null)
const fileKey = ref(0)
const form = reactive(emptyForm())

const rules = {
  name: [{ required: true, message: '请输入单位名称', trigger: 'blur' }],
  organizerType: [{ required: true, message: '请选择类型', trigger: 'change' }]
}

function emptyForm() {
  return { name: '', organizerType: 'CO_ORGANIZER', websiteUrl: '', displayOrder: 0 }
}

async function load() {
  loading.value = true
  try {
    const res = await listOrganizers()
    rows.value = res.data || []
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
  Object.assign(form, emptyForm())
  resetFile()
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    name: row.name || '',
    organizerType: row.organizerType || 'CO_ORGANIZER',
    websiteUrl: row.websiteUrl || '',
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
  saving.value = true
  try {
    if (editingId.value) {
      await updateOrganizer(editingId.value, { ...form }, file.value)
    } else {
      await createOrganizer({ ...form }, file.value)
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
    await ElMessageBox.confirm(`确定删除「${row.name}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteOrganizer(row.id)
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
  margin-bottom: 12px;
}
.logo-thumb {
  max-width: 100px;
  max-height: 40px;
  object-fit: contain;
}
.muted {
  color: #c0c4cc;
  font-size: 13px;
}
</style>
