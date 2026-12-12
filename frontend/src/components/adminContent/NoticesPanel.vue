<template>
  <div>
    <div class="panel-toolbar">
      <el-button type="primary" @click="openCreate">发布通知</el-button>
    </div>
    <el-table v-loading="loading" :data="rows" border>
      <el-table-column prop="title" label="标题" min-width="220" />
      <el-table-column prop="publisher" label="发布人" width="130" />
      <el-table-column label="最后保存" width="160">
        <template #default="{ row }">{{ formatDateTime(row.updatedAt) }}</template>
      </el-table-column>
      <el-table-column label="紧急" width="80" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.urgent" type="danger" size="small">紧急</el-tag>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column label="有效期" min-width="230">
        <template #default="{ row }">{{ validity(row) }}</template>
      </el-table-column>
      <el-table-column label="PDF" width="80">
        <template #default="{ row }">
          <el-link v-if="row.pdfUrl" type="primary" :href="row.pdfUrl" target="_blank">查看</el-link>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="140">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑通知' : '发布通知'" width="640px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="300" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="form.content" type="textarea" :rows="5" />
        </el-form-item>
        <el-form-item label="发布人">
          <el-input v-model="form.publisher" maxlength="200" />
        </el-form-item>
        <el-form-item label="紧急">
          <el-switch v-model="form.isUrgent" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="生效时间">
              <el-date-picker
                v-model="form.validFrom"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="可留空"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="失效时间">
              <el-date-picker
                v-model="form.validUntil"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="可留空"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="PDF">
          <ContentFileField
            :key="fileKey"
            v-model="file"
            accept=".pdf"
            tip="仅 PDF，≤20MB；不选则保留原附件"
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
import { createNotice, deleteNotice, listNotices, updateNotice } from '../../api/adminContent'
import { formatDateTime } from '../../utils/format'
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
  title: [{ required: true, message: '请输入通知标题', trigger: 'blur' }]
}

function emptyForm() {
  return {
    title: '',
    content: '',
    publisher: '',
    isUrgent: false,
    validFrom: '',
    validUntil: ''
  }
}

function validity(row) {
  const from = row.validFrom ? formatDateTime(row.validFrom) : '不限'
  const until = row.validUntil ? formatDateTime(row.validUntil) : '不限'
  return `${from} 至 ${until}`
}

async function load() {
  loading.value = true
  try {
    const res = await listNotices()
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
    content: row.content || '',
    publisher: row.publisher || '',
    isUrgent: !!row.urgent,
    validFrom: row.validFrom || '',
    validUntil: row.validUntil || ''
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
      await updateNotice(editingId.value, { ...form }, file.value)
    } else {
      await createNotice({ ...form }, file.value)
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
    await ElMessageBox.confirm(`确定删除通知「${row.title}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteNotice(row.id)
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
.muted {
  color: #c0c4cc;
  font-size: 13px;
}
</style>
