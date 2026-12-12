<template>
  <div class="page-card bidding-page">
    <div class="page-head">
      <div>
        <h2>论文竞标</h2>
        <p class="sub">
          表达你对论文的评审意愿；竞标只影响自动分配得分，有利益冲突请直接声明回避。
        </p>
      </div>
      <el-button @click="load">刷新</el-button>
    </div>

    <el-skeleton v-if="loading" :rows="5" animated />
    <template v-else>
      <el-empty v-if="rows.length === 0" description="暂无可竞标论文" />
      <div v-else class="paper-list">
        <el-card v-for="item in rows" :key="item.paperId" shadow="never" class="paper-card">
          <div class="paper-head">
            <div>
              <div class="paper-title">
                {{ item.titleZh || item.titleEn || '未填写标题' }}
              </div>
              <div class="paper-meta">
                <span>{{ item.paperNo }}</span>
                <el-tag size="small" :type="statusType(item.status)">
                  {{ statusLabel(item.status) }}
                </el-tag>
              </div>
            </div>
            <el-tag v-if="item.declaredConflict" type="danger">已声明冲突</el-tag>
            <el-tag v-else-if="item.bidPreference" :type="bidType(item.bidPreference)">
              {{ bidLabel(item.bidPreference) }}
            </el-tag>
          </div>

          <p class="keywords">{{ item.keywords || '暂无关键词' }}</p>

          <el-alert
            v-if="item.declaredConflict"
            type="warning"
            :closable="false"
            show-icon
            :title="`已声明利益冲突：${item.conflictReason || '未填写原因'}`"
          />

          <div class="bid-row">
            <el-select
              v-model="drafts[item.paperId].preference"
              class="preference-select"
              placeholder="选择意愿"
              :disabled="item.declaredConflict"
            >
              <el-option label="很想审（EAGER）" value="EAGER" />
              <el-option label="愿意审（WILLING）" value="WILLING" />
              <el-option label="中立（NEUTRAL）" value="NEUTRAL" />
              <el-option label="不太想审（RELUCTANT）" value="RELUCTANT" />
            </el-select>
            <el-input
              v-model="drafts[item.paperId].note"
              placeholder="备注（可选）"
              maxlength="500"
              :disabled="item.declaredConflict"
            />
            <el-button
              type="primary"
              :disabled="item.declaredConflict"
              @click="saveBid(item)"
            >
              保存竞标
            </el-button>
            <el-button
              v-if="item.bidPreference"
              :disabled="item.declaredConflict"
              @click="withdrawBid(item)"
            >
              撤回竞标
            </el-button>
          </div>

          <div class="conflict-row">
            <el-button
              v-if="!item.declaredConflict"
              type="danger"
              link
              @click="declare(item)"
            >
              声明利益冲突并回避
            </el-button>
            <el-button v-else type="warning" link @click="withdrawConflict(item)">
              撤回冲突声明
            </el-button>
          </div>
        </el-card>
      </div>
    </template>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  declareConflict,
  deleteBid,
  listBiddingPapers,
  putBid,
  withdrawConflict as removeConflict
} from '../api/bidding'

const rows = ref([])
const drafts = reactive({})
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await listBiddingPapers()
    rows.value = res.data || []
    rows.value.forEach((item) => {
      drafts[item.paperId] = {
        preference: item.bidPreference || 'NEUTRAL',
        note: item.bidNote || ''
      }
    })
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

async function saveBid(item) {
  const draft = drafts[item.paperId]
  if (!draft?.preference) {
    ElMessage.warning('请选择竞标意愿')
    return
  }
  try {
    await putBid(item.paperId, {
      preference: draft.preference,
      note: draft.note || null
    })
    ElMessage.success('竞标已保存')
    await load()
  } catch {
    // 全局拦截器已提示错误
  }
}

async function withdrawBid(item) {
  try {
    await deleteBid(item.paperId)
    ElMessage.success('竞标已撤回')
    await load()
  } catch {
    // 全局拦截器已提示错误
  }
}

async function declare(item) {
  let reason
  try {
    const result = await ElMessageBox.prompt(
      '请填写利益冲突原因（如：同单位、师生、合作者等）',
      '声明利益冲突',
      {
        confirmButtonText: '提交',
        cancelButtonText: '取消',
        inputValidator: (value) => (value && value.trim() ? true : '请填写原因')
      }
    )
    reason = result.value
  } catch {
    return
  }
  try {
    await declareConflict(item.paperId, reason.trim())
    ElMessage.success('已声明利益冲突')
    await load()
  } catch {
    // 全局拦截器已提示错误
  }
}

async function withdrawConflict(item) {
  try {
    await removeConflict(item.paperId)
    ElMessage.success('已撤回冲突声明')
    await load()
  } catch {
    // 全局拦截器已提示错误
  }
}

function statusLabel(code) {
  if (code === 'SUBMITTED') return '已提交'
  if (code === 'REVIEW_RETURNED') return '评审意见已返回'
  return code
}

function statusType(code) {
  if (code === 'SUBMITTED') return 'primary'
  if (code === 'REVIEW_RETURNED') return 'info'
  return 'info'
}

function bidLabel(code) {
  const labels = {
    EAGER: '很想审',
    WILLING: '愿意审',
    NEUTRAL: '中立',
    RELUCTANT: '不太想审'
  }
  return labels[code] || code
}

function bidType(code) {
  if (code === 'EAGER') return 'success'
  if (code === 'WILLING') return 'primary'
  if (code === 'RELUCTANT') return 'warning'
  return 'info'
}

onMounted(load)
</script>

<style scoped>
.bidding-page {
  max-width: 1100px;
}
.paper-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.paper-card {
  border-color: #ebeef5;
}
.paper-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}
.paper-title {
  font-size: 16px;
  font-weight: 600;
}
.paper-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #909399;
  font-size: 13px;
  margin-top: 4px;
}
.keywords {
  color: #606266;
  font-size: 13px;
  margin: 10px 0;
}
.bid-row {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-top: 12px;
}
.preference-select {
  width: 180px;
  flex-shrink: 0;
}
.conflict-row {
  display: flex;
  justify-content: flex-end;
  margin-top: 10px;
}
</style>
