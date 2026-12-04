<template>
  <div class="keyword-editor">
    <div class="editor-head">
      <h3>关键词</h3>
      <span class="count">{{ props.modelValue.length }} / 5</span>
    </div>
    <p class="hint">
      草稿可以只填中文或英文；提交送审前需要 3–5 个，且每个关键词中英文都要填写。重复项会自动去重。
    </p>

    <div
      v-for="(keyword, index) in props.modelValue"
      :key="index"
      class="keyword-row"
    >
      <el-input
        :model-value="keyword.keywordZh"
        placeholder="中文关键词"
        @update:model-value="setField(index, 'keywordZh', $event)"
      />
      <el-input
        :model-value="keyword.keywordEn"
        placeholder="English keyword"
        @update:model-value="setField(index, 'keywordEn', $event)"
      />
      <el-button type="danger" plain @click="remove(index)">删除</el-button>
    </div>

    <el-empty
      v-if="props.modelValue.length === 0"
      description="还没有关键词"
      :image-size="60"
    />

    <el-button
      type="primary"
      plain
      :disabled="props.modelValue.length >= 5"
      @click="add"
    >
      添加关键词
    </el-button>
  </div>
</template>

<script setup>
const props = defineProps({
  modelValue: {
    type: Array,
    default: () => []
  }
})
const emit = defineEmits(['update:modelValue'])

function emitRows(rows) {
  emit('update:modelValue', rows)
}

function add() {
  if (props.modelValue.length >= 5) {
    return
  }
  emitRows([...props.modelValue, { keywordZh: '', keywordEn: '' }])
}

function remove(index) {
  const rows = props.modelValue.slice()
  rows.splice(index, 1)
  emitRows(rows)
}

function setField(index, field, value) {
  const rows = props.modelValue.map((row, rowIndex) =>
    rowIndex === index ? { ...row, [field]: value } : row
  )
  emitRows(rows)
}
</script>

<style scoped>
.keyword-editor {
  margin-bottom: 8px;
}
.editor-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.editor-head h3 {
  margin: 0;
  font-size: 16px;
}
.count {
  color: #909399;
  font-size: 13px;
}
.hint {
  color: #909399;
  font-size: 13px;
  margin: 6px 0 14px;
}
.keyword-row {
  display: grid;
  grid-template-columns: 1fr 1fr auto;
  gap: 12px;
  margin-bottom: 10px;
}
</style>
