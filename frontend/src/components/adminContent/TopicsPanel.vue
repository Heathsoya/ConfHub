<template>
  <div>
    <div class="panel-toolbar">
      <el-button type="primary" @click="openCreate">新增专题</el-button>
    </div>
    <el-table v-loading="loading" :data="rows" border>
      <el-table-column prop="name" label="专题名称" min-width="180" />
      <el-table-column prop="description" label="简介" min-width="260" show-overflow-tooltip />
      <el-table-column prop="reportCount" label="报告数" width="90" align="center" />
      <el-table-column prop="displayOrder" label="排序" width="80" align="center" />
      <el-table-column label="操作" width="140">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑专题' : '新增专题'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="专题名称" prop="name">
          <el-input v-model="form.name" maxlength="200" />
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="form.description" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item label="报告数量">
          <el-input-number v-model="form.reportCount" :min="0" />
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
import { createTopic, deleteTopic, listTopics, updateTopic } from '../../api/adminContent'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()
const form = reactive(emptyForm())

const rules = {
  name: [{ required: true, message: '请输入专题名称', trigger: 'blur' }]
}

function emptyForm() {
  return { name: '', description: '', reportCount: 0, displayOrder: 0 }
}

async function load() {
  loading.value = true
  try {
    const res = await listTopics()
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
    name: row.name || '',
    description: row.description || '',
    reportCount: row.reportCount ?? 0,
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
      await updateTopic(editingId.value, { ...form })
    } else {
      await createTopic({ ...form })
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
    await ElMessageBox.confirm(`确定删除专题「${row.name}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteTopic(row.id)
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
