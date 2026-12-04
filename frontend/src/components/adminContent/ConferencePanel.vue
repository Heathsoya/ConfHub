<template>
  <el-form
    ref="formRef"
    v-loading="loading"
    :model="form"
    :rules="rules"
    label-width="90px"
    class="panel-form"
  >
    <el-form-item label="会议名称" prop="name">
      <el-input v-model="form.name" maxlength="200" />
    </el-form-item>
    <el-form-item label="会议简介">
      <el-input v-model="form.introduction" type="textarea" :rows="4" />
    </el-form-item>
    <el-form-item label="写作要求">
      <el-input v-model="form.cfpText" type="textarea" :rows="7" />
    </el-form-item>
    <el-form-item label="会议地点">
      <el-input v-model="form.venue" maxlength="300" />
    </el-form-item>
    <el-row :gutter="16">
      <el-col :span="12">
        <el-form-item label="联系邮箱" prop="contactEmail">
          <el-input v-model="form.contactEmail" maxlength="255" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="联系电话">
          <el-input v-model="form.contactPhone" maxlength="30" />
        </el-form-item>
      </el-col>
    </el-row>
    <el-form-item>
      <el-button type="primary" :loading="saving" @click="save">保存会议信息</el-button>
    </el-form-item>
  </el-form>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getConference, updateConference } from '../../api/adminContent'

const formRef = ref()
const loading = ref(false)
const saving = ref(false)
const form = reactive(emptyForm())

const rules = {
  name: [{ required: true, message: '请输入会议名称', trigger: 'blur' }],
  contactEmail: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }]
}

function emptyForm() {
  return {
    name: '',
    introduction: '',
    cfpText: '',
    venue: '',
    contactEmail: '',
    contactPhone: ''
  }
}

async function load() {
  loading.value = true
  try {
    const res = await getConference()
    const data = res.data || {}
    Object.assign(form, {
      name: data.name || '',
      introduction: data.introduction || '',
      cfpText: data.cfpText || '',
      venue: data.venue || '',
      contactEmail: data.contactEmail || '',
      contactPhone: data.contactPhone || ''
    })
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

async function save() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  saving.value = true
  try {
    await updateConference({ ...form })
    ElMessage.success('会议信息已保存')
  } catch {
    // 全局拦截器已提示错误
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.panel-form {
  max-width: 760px;
}
</style>
