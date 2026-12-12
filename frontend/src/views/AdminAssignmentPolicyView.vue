<template>
  <div v-loading="loading" class="page-card policy-page">
    <div class="page-head">
      <div>
        <h2>自动分配设置</h2>
        <p class="sub">
          定时扫描“已提交”论文，按关键词、竞标和负载自动生成评审方案；
          默认只生成 DRAFT，由管理员确认后发布。
        </p>
      </div>
      <el-button @click="runNow" :loading="running" type="primary">
        立即执行一次
      </el-button>
    </div>

    <el-form label-width="150px" class="policy-form">
      <el-form-item label="开启定时分配">
        <el-switch v-model="form.enabled" />
        <span class="hint">关闭后仍可手动“立即执行”</span>
      </el-form-item>
      <el-form-item label="扫描间隔（分钟）">
        <el-input-number v-model="form.intervalMinutes" :min="1" :max="10080" />
      </el-form-item>
      <el-form-item label="目标评审人数">
        <el-input-number v-model="form.requiredReviewers" :min="1" :max="5" />
      </el-form-item>
      <el-form-item label="满额后自动发布">
        <el-switch v-model="form.autoPublish" />
        <span class="hint">建议关闭，由管理员检查后再发布</span>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="saving" @click="save">保存设置</el-button>
      </el-form-item>
    </el-form>

    <el-descriptions :column="3" border class="summary">
      <el-descriptions-item label="上次执行">
        {{ policy.lastRunAt ? formatDateTime(policy.lastRunAt) : '尚未执行' }}
      </el-descriptions-item>
      <el-descriptions-item label="策略更新">
        {{ policy.updatedAt ? formatDateTime(policy.updatedAt) : '—' }}
      </el-descriptions-item>
      <el-descriptions-item label="当前状态">
        <el-tag :type="policy.enabled ? 'success' : 'info'">
          {{ policy.enabled ? '定时开启' : '定时关闭' }}
        </el-tag>
      </el-descriptions-item>
    </el-descriptions>

    <el-alert
      v-if="result"
      :title="result.message"
      type="success"
      :closable="false"
      show-icon
      class="result"
    >
      <p>
        扫描 {{ result.papersScanned }} 篇，新建轮次 {{ result.roundsCreated }}，
        新增分配 {{ result.assignmentsCreated }}，发布 {{ result.published }}，
        专家不足 {{ result.shortages }}，跳过 {{ result.skipped }}。
      </p>
    </el-alert>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      class="note"
      title="执行规则"
    >
      <p>1. 只处理状态为“已提交”的论文；已发布/已完成的轮次不会重复创建。</p>
      <p>2. 上一轮已完成且作者重新提交时，会自动创建下一轮 DRAFT 方案。</p>
      <p>3. 声明 COI、邮箱冲突、满载和已分配的专家仍会被排除。</p>
      <p>4. 人数不足时保留 DRAFT 并写管理员提醒，不强行发布。</p>
    </el-alert>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getAssignmentPolicy,
  runAutoAssignment,
  updateAssignmentPolicy
} from '../api/assignmentPolicy'
import { formatDateTime } from '../utils/format'

const loading = ref(false)
const saving = ref(false)
const running = ref(false)
const policy = ref({})
const result = ref(null)
const form = reactive({
  enabled: false,
  intervalMinutes: 30,
  requiredReviewers: 2,
  autoPublish: false
})

async function load() {
  loading.value = true
  try {
    const res = await getAssignmentPolicy()
    policy.value = res.data || {}
    form.enabled = !!policy.value.enabled
    form.intervalMinutes = policy.value.intervalMinutes ?? 30
    form.requiredReviewers = policy.value.requiredReviewers ?? 2
    form.autoPublish = !!policy.value.autoPublish
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    const res = await updateAssignmentPolicy({
      enabled: form.enabled,
      intervalMinutes: form.intervalMinutes,
      requiredReviewers: form.requiredReviewers,
      autoPublish: form.autoPublish
    })
    policy.value = res.data || {}
    ElMessage.success('自动分配设置已保存')
  } catch {
    // 全局拦截器已提示错误
  } finally {
    saving.value = false
  }
}

async function runNow() {
  running.value = true
  result.value = null
  try {
    const res = await runAutoAssignment()
    result.value = res.data
    ElMessage.success(res.data?.message || '执行完成')
    await load()
  } catch {
    // 全局拦截器已提示错误
  } finally {
    running.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.policy-page {
  max-width: 900px;
}
.policy-form {
  margin-top: 20px;
}
.hint {
  margin-left: 12px;
  color: #909399;
  font-size: 12px;
}
.summary {
  margin: 10px 0 20px;
}
.result {
  margin-top: 16px;
}
.result p {
  margin: 4px 0 0;
}
.note {
  margin-top: 20px;
}
.note p {
  margin: 2px 0;
  font-size: 13px;
}
</style>
