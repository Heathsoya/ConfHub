<template>
  <div class="affiliation-editor">
    <div class="editor-head">
      <span class="label">署名单位</span>
      <el-button size="small" type="primary" plain @click="add">添加单位</el-button>
    </div>
    <p class="hint">每位作者至少一个单位；单位细化到二级单位，如「XX大学ZZ学院」，并填写所在地邮编。</p>

    <div
      v-for="(affiliation, index) in props.modelValue"
      :key="index"
      class="affiliation-row"
    >
      <el-input
        :model-value="affiliation.affiliationName"
        placeholder="单位名称（XX大学ZZ学院）"
        @update:model-value="setField(index, 'affiliationName', $event)"
      />
      <el-input
        :model-value="affiliation.postalCode"
        placeholder="邮编"
        maxlength="20"
        @update:model-value="setField(index, 'postalCode', $event)"
      />
      <el-button type="danger" plain @click="remove(index)">删除</el-button>
    </div>

    <el-empty
      v-if="props.modelValue.length === 0"
      description="还没有署名单位"
      :image-size="50"
    />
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
  emitRows([...props.modelValue, { affiliationName: '', postalCode: '' }])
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
.affiliation-editor {
  margin-top: 10px;
}
.editor-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.label {
  font-size: 13px;
  color: #606266;
}
.hint {
  color: #909399;
  font-size: 12px;
  margin: 4px 0 10px;
}
.affiliation-row {
  display: grid;
  grid-template-columns: 1fr 140px auto;
  gap: 10px;
  margin-bottom: 8px;
}
</style>
