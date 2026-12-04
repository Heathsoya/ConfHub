<template>
  <div class="page-card public-page">
    <div class="page-head">
      <div>
        <h2>专家介绍</h2>
        <p class="sub">会议主席、程序委员会委员与主题报告专家</p>
      </div>
    </div>

    <el-skeleton v-if="loading" :rows="6" animated />
    <template v-else>
      <el-empty v-if="!groups.length" description="专家信息待公布" />
      <section v-for="group in groups" :key="group.type" class="section">
        <h3 class="section-title">{{ group.label }}</h3>
        <div class="expert-grid">
          <div v-for="expert in group.items" :key="expert.id" class="expert-card">
            <el-avatar :size="72" :src="expert.photoUrl || undefined" class="expert-photo">
              {{ (expert.name || '?').charAt(0) }}
            </el-avatar>
            <div class="expert-body">
              <div class="expert-name">
                {{ expert.name }}
                <el-tag v-if="expert.gender" size="small" type="info">{{ expert.gender }}</el-tag>
              </div>
              <div v-if="expert.workUnit" class="expert-unit">{{ expert.workUnit }}</div>
              <div v-if="expert.address || expert.postalCode" class="expert-addr">
                {{ [expert.address, expert.postalCode].filter(Boolean).join(' ') }}
              </div>
              <p v-if="expert.bio" class="expert-bio">{{ expert.bio }}</p>
              <el-link
                v-if="expert.personalWebsite"
                type="primary"
                :href="expert.personalWebsite"
                target="_blank"
                rel="noopener"
              >
                个人主页
              </el-link>
            </div>
          </div>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getExperts } from '../api/publicContent'
import { publicLabel } from '../utils/publicLabels'

const loading = ref(false)
const experts = ref([])

// 后端已按 CHAIR → COMMITTEE → KEYNOTE 排序，这里保持顺序分组
const groups = computed(() => {
  const result = []
  for (const type of ['CHAIR', 'COMMITTEE', 'KEYNOTE']) {
    const items = experts.value.filter((expert) => expert.expertType === type)
    if (items.length) {
      result.push({ type, label: publicLabel(type), items })
    }
  }
  return result
})

async function load() {
  loading.value = true
  try {
    const res = await getExperts()
    experts.value = res.data || []
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.section {
  margin-top: 24px;
}
.section-title {
  font-size: 18px;
  margin: 0 0 14px;
  padding-left: 10px;
  border-left: 4px solid #409eff;
}
.expert-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 16px;
}
.expert-card {
  display: flex;
  gap: 14px;
  padding: 16px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
}
.expert-photo {
  flex-shrink: 0;
  background: #ecf5ff;
  color: #409eff;
  font-size: 22px;
}
.expert-body {
  min-width: 0;
}
.expert-name {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 16px;
  font-weight: 600;
}
.expert-unit {
  color: #606266;
  font-size: 13px;
  margin-top: 4px;
}
.expert-addr {
  color: #909399;
  font-size: 12px;
  margin-top: 2px;
}
.expert-bio {
  color: #606266;
  font-size: 13px;
  line-height: 1.6;
  margin: 8px 0;
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
