<template>
  <div>
    <div class="panel-toolbar">
      <el-button type="primary" @click="openCreate">新增报告</el-button>
    </div>
    <el-table v-loading="loading" :data="rows" border>
      <el-table-column prop="title" label="报告标题" min-width="220" />
      <el-table-column prop="expertName" label="报告人" width="120" />
      <el-table-column label="类型" width="100">
        <template #default="{ row }">{{ reportTypeLabel(row.reportType) }}</template>
      </el-table-column>
      <el-table-column prop="topicName" label="专题" width="160" />
      <el-table-column label="时间" width="180">
        <template #default="{ row }">{{ formatDateTime(row.startAt) }}</template>
      </el-table-column>
      <el-table-column prop="location" label="地点" width="120" />
      <el-table-column label="PPT" width="80">
        <template #default="{ row }">
          <el-link v-if="row.pptUrl" type="primary" :href="row.pptUrl" target="_blank">查看</el-link>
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

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑报告' : '新增报告'" width="640px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="报告标题" prop="title">
          <el-input v-model="form.title" maxlength="300" />
        </el-form-item>
        <el-form-item label="报告人" prop="expertId">
          <el-select v-model="form.expertId" filterable placeholder="选择专家" style="width: 100%">
            <el-option
              v-for="expert in experts"
              :key="expert.id"
              :label="`${expert.name}（${publicLabel(expert.expertType)}）`"
              :value="expert.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="专题">
          <el-select v-model="form.topicId" clearable placeholder="可不选" style="width: 100%">
            <el-option v-for="topic in topics" :key="topic.id" :label="topic.name" :value="topic.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.reportType" style="width: 100%">
            <el-option label="主题报告" value="KEYNOTE" />
            <el-option label="专题报告" value="SESSION" />
          </el-select>
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="form.summary" type="textarea" :rows="3" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="开始时间">
              <el-date-picker
                v-model="form.startAt"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="可留空"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间">
              <el-date-picker
                v-model="form.endAt"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="可留空"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="地点">
          <el-input v-model="form.location" maxlength="200" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.displayOrder" :min="0" />
        </el-form-item>
        <el-form-item label="PPT">
          <ContentFileField
            :key="fileKey"
            v-model="file"
            accept=".ppt,.pptx,.pdf"
            tip="ppt/pptx/pdf，≤50MB；不选则保留原 PPT"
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
  createReport,
  deleteReport,
  listContentExperts,
  listReports,
  listTopics,
  updateReport
} from '../../api/adminContent'
import { formatDateTime } from '../../utils/format'
import { publicLabel, reportTypeLabel } from '../../utils/publicLabels'
import ContentFileField from '../ContentFileField.vue'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const experts = ref([])
const topics = ref([])
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()
const file = ref(null)
const fileKey = ref(0)
const form = reactive(emptyForm())

const rules = {
  title: [{ required: true, message: '请输入报告标题', trigger: 'blur' }],
  expertId: [{ required: true, message: '请选择报告人', trigger: 'change' }]
}

function emptyForm() {
  return {
    title: '',
    expertId: null,
    topicId: null,
    reportType: 'KEYNOTE',
    summary: '',
    startAt: '',
    endAt: '',
    location: '',
    displayOrder: 0
  }
}

async function load() {
  loading.value = true
  try {
    const [reportRes, topicRes, expertRes] = await Promise.all([
      listReports(),
      listTopics(),
      listContentExperts()
    ])
    rows.value = reportRes.data || []
    topics.value = topicRes.data || []
    experts.value = expertRes.data || []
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
    expertId: row.expertId ?? null,
    topicId: row.topicId ?? null,
    reportType: row.reportType || 'KEYNOTE',
    summary: row.summary || '',
    startAt: row.startAt || '',
    endAt: row.endAt || '',
    location: row.location || '',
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
      await updateReport(editingId.value, { ...form }, file.value)
    } else {
      await createReport({ ...form }, file.value)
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
    await ElMessageBox.confirm(`确定删除报告「${row.title}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteReport(row.id)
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
