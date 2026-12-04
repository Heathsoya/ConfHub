<template>
  <div class="page-card public-page register-page">
    <template v-if="!result">
      <div class="page-head">
        <div>
          <h2>参会报名</h2>
          <p class="sub">填写参会信息完成在线报名，报名邮箱不可重复。</p>
        </div>
      </div>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="96px"
        label-position="right"
        @submit.prevent="submit"
      >
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" maxlength="100" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" maxlength="255" placeholder="用于接收报名确认，不可重复" />
        </el-form-item>
        <el-form-item label="电话" prop="phone">
          <el-input v-model="form.phone" maxlength="30" placeholder="选填" />
        </el-form-item>
        <el-form-item label="工作单位" prop="workUnit">
          <el-input v-model="form.workUnit" maxlength="300" placeholder="选填" />
        </el-form-item>
        <el-form-item label="邮编" prop="postalCode">
          <el-input v-model="form.postalCode" maxlength="20" placeholder="选填" />
        </el-form-item>
        <el-form-item label="报名类型" prop="attendeeType">
          <el-select v-model="form.attendeeType" class="full">
            <el-option
              v-for="option in attendeeTypes"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model="form.remark"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="选填，如饮食/住宿需求"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" native-type="submit" :loading="submitting">提交报名</el-button>
        </el-form-item>
      </el-form>
    </template>

    <el-result v-else icon="success" title="报名成功">
      <template #sub-title>
        <p>报名编号：{{ result.id }}</p>
        <p>报名邮箱：{{ result.email }}</p>
        <p>报名时间：{{ formatDateTime(result.createdAt) }}</p>
      </template>
      <template #extra>
        <el-button type="primary" @click="reset">再报一位</el-button>
        <el-button @click="router.push('/')">返回首页</el-button>
      </template>
    </el-result>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { registerAttendee } from '../api/publicContent'
import { formatDateTime } from '../utils/format'

const router = useRouter()
const formRef = ref()
const submitting = ref(false)
const result = ref(null)

const attendeeTypes = [
  { value: 'GENERAL', label: '普通参会' },
  { value: 'STUDENT', label: '学生' },
  { value: 'AUTHOR', label: '论文作者' },
  { value: 'EXPERT', label: '评审/报告专家' }
]

function emptyForm() {
  return {
    name: '',
    email: '',
    phone: '',
    workUnit: '',
    postalCode: '',
    attendeeType: 'GENERAL',
    remark: ''
  }
}

const form = reactive(emptyForm())
const rules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ]
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    const res = await registerAttendee({ ...form })
    result.value = res.data
    ElMessage.success('报名成功')
  } catch {
    // 全局拦截器已提示错误（含重复邮箱 409）
  } finally {
    submitting.value = false
  }
}

function reset() {
  Object.assign(form, emptyForm())
  result.value = null
  formRef.value?.clearValidate()
}
</script>

<style scoped>
.register-page {
  max-width: 640px;
}
</style>
