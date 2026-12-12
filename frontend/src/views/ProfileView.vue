<template>
  <div class="page-card">
    <div class="page-head">
      <div>
        <h2>个人资料</h2>
        <p class="sub">登录邮箱：{{ auth.user?.email }}</p>
      </div>
      <div>
        <el-tag v-for="role in auth.roles" :key="role" type="info" class="role-tag">
          {{ roleLabel(role) }}
        </el-tag>
      </div>
    </div>

    <el-alert v-if="canApply" type="success" :closable="false" show-icon class="apply-alert">
      <template #title>
        您是报告专家，可以申请成为评审专家
        <el-button type="primary" size="small" :loading="applying" class="apply-button" @click="handleApply">
          申请成为评审专家
        </el-button>
      </template>
    </el-alert>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" v-loading="loading">
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="真实姓名" prop="realName">
            <el-input v-model="form.realName" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="姓名拼音" prop="namePinyin">
            <el-input v-model="form.namePinyin" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="性别" prop="gender">
            <el-select v-model="form.gender" placeholder="请选择" style="width: 100%">
              <el-option label="男" value="MALE" />
              <el-option label="女" value="FEMALE" />
              <el-option label="其他" value="OTHER" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="学历" prop="education">
            <el-input v-model="form.education" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="职称" prop="title">
            <el-input v-model="form.title" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="联系电话" prop="phone">
            <el-input v-model="form.phone" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="工作单位" prop="workUnit">
            <el-input v-model="form.workUnit" placeholder="如：XX大学ZZ学院" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="邮编" prop="postalCode">
            <el-input v-model="form.postalCode" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="通讯地址" prop="address">
            <el-input v-model="form.address" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="个人主页" prop="personalWebsite">
            <el-input v-model="form.personalWebsite" />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="照片地址" prop="photoPath">
            <el-input v-model="form.photoPath" placeholder="照片 URL 或相对路径；报告专家会同步到专家介绍页" />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="个人简介" prop="bio">
            <el-input v-model="form.bio" type="textarea" :rows="4" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-button type="primary" :loading="saving" @click="save">保存资料</el-button>
    </el-form>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getProfile, updateProfile } from '../api/profile'
import { applyReviewer } from '../api/reviewer'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const formRef = ref()
const loading = ref(false)
const saving = ref(false)
const applying = ref(false)
const form = reactive(emptyForm())
const canApply = computed(
  () => auth.roles.includes('SPEAKER') && !auth.roles.includes('REVIEWER')
)

const rules = {
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  education: [{ required: true, message: '请输入学历', trigger: 'blur' }],
  title: [{ required: true, message: '请输入职称', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入联系电话', trigger: 'blur' }],
  workUnit: [{ required: true, message: '请输入工作单位', trigger: 'blur' }],
  postalCode: [{ required: true, message: '请输入邮编', trigger: 'blur' }]
}

const roleLabels = {
  ADMIN: '管理员',
  AUTHOR: '作者',
  REVIEWER: '评审专家',
  SPEAKER: '报告专家'
}

function roleLabel(role) {
  return roleLabels[role] || role
}

function emptyForm() {
  return {
    realName: '',
    namePinyin: '',
    gender: '',
    education: '',
    title: '',
    phone: '',
    workUnit: '',
    postalCode: '',
    address: '',
    personalWebsite: '',
    photoPath: '',
    bio: ''
  }
}

function fillForm(data) {
  Object.keys(form).forEach((key) => {
    form[key] = data[key] ?? ''
  })
}

async function load() {
  loading.value = true
  try {
    const res = await getProfile()
    fillForm(res.data)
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
    const res = await updateProfile(form)
    fillForm(res.data)
    auth.setProfile(res.data)
    ElMessage.success('资料已保存')
  } catch {
    // 全局拦截器已提示错误
  } finally {
    saving.value = false
  }
}

async function handleApply() {
  applying.value = true
  try {
    await applyReviewer()
    await auth.fetchMe()
    ElMessage.success('已申请成为评审专家，请补充可评审关键词')
    router.push('/reviewer/profile')
  } catch {
    // 全局拦截器已提示错误
  } finally {
    applying.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.page-head {
  margin-bottom: 8px;
}
.apply-alert {
  margin-bottom: 16px;
}
.apply-button {
  margin-left: 12px;
}
.page-head h2 {
  margin: 0;
}
.role-tag {
  margin-left: 6px;
}
</style>
