<template>
  <div>
    <div class="panel-toolbar">
      <el-button type="primary" @click="openCreate">新增日程</el-button>
    </div>
    <el-table v-loading="loading" :data="rows" border>
      <el-table-column prop="itemDate" label="日期" width="120" />
      <el-table-column label="时间" width="140">
        <template #default="{ row }">{{ timeRange(row) }}</template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="200" />
      <el-table-column label="类型" width="110">
        <template #default="{ row }">{{ scheduleTypeLabel(row.itemType) }}</template>
      </el-table-column>
      <el-table-column prop="location" label="地点" min-width="160" />
      <el-table-column prop="displayOrder" label="排序" width="80" align="center" />
      <el-table-column label="操作" width="140">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑日程' : '新增日程'" width="620px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="日期" prop="itemDate">
          <el-date-picker
            v-model="form.itemDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="开始时间">
              <el-time-picker
                v-model="form.startTime"
                value-format="HH:mm"
                format="HH:mm"
                placeholder="可留空"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间">
              <el-time-picker
                v-model="form.endTime"
                value-format="HH:mm"
                format="HH:mm"
                placeholder="可留空"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="300" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.itemType" style="width: 100%">
            <el-option label="会议环节" value="SESSION" />
            <el-option label="住宿安排" value="ACCOMMODATION" />
            <el-option label="其他安排" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="地点">
          <el-input v-model="form.location" maxlength="200" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.displayOrder" :min="0" />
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
  createSchedule,
  deleteSchedule,
  listSchedule,
  updateSchedule
} from '../../api/adminContent'
import { publicLabel } from '../../utils/publicLabels'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()
const form = reactive(emptyForm())

const rules = {
  itemDate: [{ required: true, message: '请选择日期', trigger: 'change' }],
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }]
}

function emptyForm() {
  return {
    itemDate: '',
    startTime: '',
    endTime: '',
    title: '',
    itemType: 'SESSION',
    location: '',
    description: '',
    displayOrder: 0
  }
}

function timeRange(row) {
  if (!row.startTime && !row.endTime) return '—'
  return [row.startTime, row.endTime].filter(Boolean).join(' - ')
}

function scheduleTypeLabel(code) {
  return publicLabel(code)
}

async function load() {
  loading.value = true
  try {
    const res = await listSchedule()
    rows.value = res.data || []
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, emptyForm())
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    itemDate: row.itemDate || '',
    startTime: row.startTime || '',
    endTime: row.endTime || '',
    title: row.title || '',
    itemType: row.itemType || 'SESSION',
    location: row.location || '',
    description: row.description || '',
    displayOrder: row.displayOrder ?? 0
  })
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
      await updateSchedule(editingId.value, { ...form })
    } else {
      await createSchedule({ ...form })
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
    await ElMessageBox.confirm(`确定删除「${row.title}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteSchedule(row.id)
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
