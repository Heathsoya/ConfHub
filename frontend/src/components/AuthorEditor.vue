<template>
  <div class="author-editor">
    <div class="editor-head">
      <h3>作者</h3>
      <el-button type="primary" plain @click="addAuthor">添加作者</el-button>
    </div>
    <p class="hint">
      支持多位作者、并列一作、多个通讯作者；通讯作者必须填写邮箱和次序，邮箱/次序不能重复。
      拖动左侧手柄或使用上移/下移调整顺序。
    </p>

    <el-empty
      v-if="props.modelValue.length === 0"
      description="还没有作者"
      :image-size="60"
    />

    <div
      v-for="(author, index) in props.modelValue"
      :key="index"
      class="author-card"
      :class="{ dragging: dragIndex === index }"
      @dragover.prevent
      @drop="onDrop(index)"
    >
      <div class="author-head">
        <span
          class="drag-handle"
          title="拖动排序"
          draggable="true"
          @dragstart="onDragStart(index, $event)"
          @dragend="clearDrag"
        >
          ⋮⋮
        </span>
        <span class="author-index">作者 {{ index + 1 }}</span>
        <div class="author-actions">
          <el-button size="small" text :disabled="index === 0" @click="move(index, -1)">
            上移
          </el-button>
          <el-button
            size="small"
            text
            :disabled="index === props.modelValue.length - 1"
            @click="move(index, 1)"
          >
            下移
          </el-button>
          <el-button size="small" type="danger" text @click="remove(index)">删除</el-button>
        </div>
      </div>

      <div class="author-fields">
        <label>
          <span>姓名</span>
          <el-input v-model="author.name" placeholder="作者姓名" />
        </label>
        <label>
          <span>拼音</span>
          <el-input v-model="author.namePinyin" placeholder="Zhang San" />
        </label>
        <label>
          <span>邮箱</span>
          <el-input v-model="author.email" placeholder="name@example.com" />
        </label>
      </div>

      <div class="author-flags">
        <el-checkbox v-model="author.coFirst">并列第一作者</el-checkbox>
        <el-checkbox
          v-model="author.corresponding"
          @change="onCorrespondingChange(author)"
        >
          通讯作者
        </el-checkbox>
        <template v-if="author.corresponding">
          <span class="order-label">通讯次序</span>
          <el-input-number
            v-model="author.correspondingOrder"
            :min="1"
            :max="99"
            size="small"
          />
        </template>
      </div>

      <AffiliationEditor v-model="author.affiliations" />
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import AffiliationEditor from './AffiliationEditor.vue'

const props = defineProps({
  modelValue: {
    type: Array,
    default: () => []
  }
})
const emit = defineEmits(['update:modelValue'])
const dragIndex = ref(null)

function emitRows(rows) {
  emit('update:modelValue', rows)
}

function emptyAuthor() {
  return {
    name: '',
    namePinyin: '',
    email: '',
    coFirst: false,
    corresponding: false,
    correspondingOrder: null,
    affiliations: [{ affiliationName: '', postalCode: '' }]
  }
}

function addAuthor() {
  emitRows([...props.modelValue, emptyAuthor()])
}

function remove(index) {
  const rows = props.modelValue.slice()
  rows.splice(index, 1)
  emitRows(rows)
}

function move(index, delta) {
  const target = index + delta
  if (target < 0 || target >= props.modelValue.length) {
    return
  }
  const rows = props.modelValue.slice()
  const [item] = rows.splice(index, 1)
  rows.splice(target, 0, item)
  emitRows(rows)
}

function nextCorrespondingOrder() {
  const used = props.modelValue
    .filter((author) => author.corresponding && author.correspondingOrder)
    .map((author) => author.correspondingOrder)
  return used.length > 0 ? Math.max(...used) + 1 : 1
}

function onCorrespondingChange(author) {
  if (author.corresponding) {
    if (!author.correspondingOrder || author.correspondingOrder < 1) {
      author.correspondingOrder = nextCorrespondingOrder()
    }
  } else {
    author.correspondingOrder = null
  }
}

function onDragStart(index, event) {
  dragIndex.value = index
  if (event?.dataTransfer) {
    event.dataTransfer.effectAllowed = 'move'
  }
}

function onDrop(index) {
  if (dragIndex.value === null || dragIndex.value === index) {
    clearDrag()
    return
  }
  const rows = props.modelValue.slice()
  const [item] = rows.splice(dragIndex.value, 1)
  rows.splice(index, 0, item)
  emitRows(rows)
  clearDrag()
}

function clearDrag() {
  dragIndex.value = null
}
</script>

<style scoped>
.author-editor {
  margin-bottom: 12px;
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
.hint {
  color: #909399;
  font-size: 13px;
  margin: 6px 0 14px;
}
.author-card {
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  padding: 14px 16px;
  margin-bottom: 14px;
  background: #fafafa;
}
.author-card.dragging {
  opacity: 0.45;
}
.author-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}
.drag-handle {
  cursor: grab;
  color: #909399;
  letter-spacing: -2px;
  user-select: none;
}
.author-index {
  font-weight: 600;
  flex: 1;
}
.author-actions {
  display: flex;
}
.author-fields {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  gap: 12px;
  margin-bottom: 8px;
}
.author-fields label {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 13px;
  color: #606266;
}
.author-flags {
  display: flex;
  align-items: center;
  gap: 16px;
  margin: 4px 0 2px;
}
.order-label {
  font-size: 13px;
  color: #606266;
}
</style>
