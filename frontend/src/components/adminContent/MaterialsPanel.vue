<template>
  <div>
    <div class="panel-toolbar">
      <el-button type="primary" @click="openCreate">上传资料</el-button>
    </div>
    <el-table v-loading="loading" :data="rows" border>
      <el-table-column prop="title" label="资料标题" min-width="200" />
      <el-table-column prop="description" label="说明" min-width="220" show-overflow-tooltip />
      <el-table-column prop="fileName" label="文件名" min-width="180" show-overflow-tooltip />
      <el-table-column label="大小" width="100">
        <template #default="{ row }">{{ formatFileSize(row.fileSize) }}</template>
      </el-table-column>
      <el-table-column prop="displayOrder" label="排序" width="80" align="center" />
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-link type="primary" :href="row.downloadUrl" target="_blank">下载</el-link>
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑资料' : '上传资料'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="资料标题" prop="title">
          <el-input v-model="form.title" maxlength="200" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.displayOrder" :min="0" />
        </el-form-item>
        <el-form-item label="文件" :required="!editingId">
          <ContentFileField
            :key="fileKey"
            v-model="file"
            accept=".pdf,.doc,.docx,.zip"
            tip="pdf/doc/docx/zip，≤20MB；编辑时不选则保留原文件"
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
  createMaterial,
  deleteMaterial,
  listMaterials,
  updateMaterial
} from '../../api/adminContent'
import { formatFileSize } from '../../utils/format'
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
  title: [{ required: true, message: '请输入资料标题', trigger: 'blur' }]
}

function emptyForm() {
  return { title: '', description: '', displayOrder: 0 }
}

async function load() {
  loading.value = true
  try {
    const res = await listMaterials()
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
    title: row.title || '',
    description: row.description || '',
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
  if (!editingId.value && !file.value) {
    ElMessage.warning('请选择要上传的文件')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateMaterial(editingId.value, { ...form }, file.value)
    } else {
      await createMaterial({ ...form }, file.value)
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
    await ElMessageBox.confirm(`确定删除资料「${row.title}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteMaterial(row.id)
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
</style>
