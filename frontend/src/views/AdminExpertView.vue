<template>
  <div class="page-card">
    <div class="page-head">
      <div>
        <h2>报告专家管理</h2>
        <p class="sub">录入后自动开户；新邮箱的初始密码在「模拟邮箱」查看，已有账号使用原密码。</p>
      </div>
      <el-button @click="load">刷新列表</el-button>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="姓名" prop="name">
            <el-input v-model="form.name" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="form.email" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="性别" prop="gender">
            <el-select v-model="form.gender" placeholder="请选择" clearable style="width: 100%">
              <el-option label="男" value="MALE" />
              <el-option label="女" value="FEMALE" />
              <el-option label="其他" value="OTHER" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="工作单位" prop="workUnit">
            <el-input v-model="form.workUnit" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="通讯地址" prop="address">
            <el-input v-model="form.address" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="邮编" prop="postalCode">
            <el-input v-model="form.postalCode" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="个人主页" prop="personalWebsite">
            <el-input v-model="form.personalWebsite" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="照片地址" prop="photoPath">
            <el-input v-model="form.photoPath" placeholder="先填图片 URL/路径，上传后续支持" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="展示顺序" prop="displayOrder">
            <el-input-number v-model="form.displayOrder" :min="0" />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="专家简介" prop="bio">
            <el-input v-model="form.bio" type="textarea" :rows="3" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-button type="primary" :loading="saving" @click="submit">创建报告专家</el-button>
      <router-link to="/admin/mailbox" class="mail-link">去模拟邮箱查看初始密码</router-link>
    </el-form>

    <el-table :data="experts" border class="expert-table">
      <el-table-column prop="expertId" label="ID" width="70" />
      <el-table-column prop="realName" label="姓名" min-width="120" />
      <el-table-column prop="email" label="邮箱" min-width="220" />
      <el-table-column prop="workUnit" label="工作单位" min-width="180" />
      <el-table-column prop="displayOrder" label="展示顺序" width="100" />
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { createExpert, listExperts } from '../api/admin'

const formRef = ref()
const saving = ref(false)
const experts = ref([])
const form = reactive(emptyForm())

const rules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ]
}

function emptyForm() {
  return {
    name: '',
    email: '',
    gender: '',
    workUnit: '',
    address: '',
    postalCode: '',
    personalWebsite: '',
    photoPath: '',
    bio: '',
    displayOrder: 0
  }
}

async function load() {
  try {
    const res = await listExperts()
    experts.value = res.data
  } catch {
    // 全局拦截器已提示错误
  }
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  saving.value = true
  try {
    await createExpert(form)
    ElMessage.success('报告专家创建成功；新邮箱的初始密码请在模拟邮箱查看')
    Object.assign(form, emptyForm())
    formRef.value?.clearValidate()
    await load()
  } catch {
    // 全局拦截器已提示错误
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.expert-table {
  margin-top: 24px;
}
.mail-link {
  margin-left: 16px;
}
</style>
