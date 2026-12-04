// 评审表枚举 → 中文标签；工作台、表单、只读视图共用。

export const TOPIC_CONFORMITY_OPTIONS = [
  { value: 'MATCH_WELL', label: '与会议主题高度匹配' },
  { value: 'MATCH_FAIR', label: '与会议主题基本匹配' },
  { value: 'MATCH_POOR', label: '与会议主题匹配度低' }
]

export const TOPIC_COVERAGE_OPTIONS = [
  { value: 'COMPREHENSIVE', label: '全面且均衡' },
  { value: 'IMPORTANT_MISSING', label: '重要内容缺失或处理较浅' },
  { value: 'PARTS_OVERSTRESSED', label: '部分内容被过度强调' }
]

export const INNOVATION_OPTIONS = [
  { value: 'HIGHLY', label: '高度创新' },
  { value: 'SUFFICIENTLY', label: '有足够创新' },
  { value: 'SLIGHTLY', label: '略有创新' },
  { value: 'NOT_NOVEL', label: '缺乏新意' }
]

export const INTEGRALITY_OPTIONS = [
  { value: 'POOR', label: '差' },
  { value: 'FAIR', label: '一般' },
  { value: 'GOOD', label: '好' },
  { value: 'OUTSTANDING', label: '优秀' }
]

export const LITERARY_OPTIONS = [
  { value: 'TOTALLY_ACCESSIBLE', label: '完全易读' },
  { value: 'MOSTLY_ACCESSIBLE', label: '大部分易读' },
  { value: 'PARTIALLY_ACCESSIBLE', label: '部分易读' },
  { value: 'INACCESSIBLE', label: '难以理解' }
]

export const TECHNICAL_DEPTH_OPTIONS = [
  { value: 'SUPERFICIAL', label: '较浅' },
  { value: 'NON_SPECIALIST', label: '适合非专家' },
  { value: 'GENERALLY_KNOWLEDGEABLE', label: '适合本领域一般读者' },
  { value: 'EXPERT_ONLY', label: '仅适合专家' }
]

export const PRESENTATION_ENGLISH_OPTIONS = [
  { value: 'SATISFACTORY', label: '满意' },
  { value: 'NEEDS_IMPROVEMENT', label: '需要改进' },
  { value: 'POOR', label: '差' }
]

export const OVERALL_ORGANIZATION_OPTIONS = [
  { value: 'SATISFACTORY', label: '满意' },
  { value: 'COULD_BE_IMPROVED', label: '可以改进' },
  { value: 'POOR', label: '差' }
]

export const RECOMMENDATION_OPTIONS = [
  { value: 'STRONGLY_ACCEPT', label: '强烈录用' },
  { value: 'ACCEPT', label: '录用' },
  { value: 'WEAKLY_ACCEPT', label: '弱录用' },
  { value: 'STRONGLY_REJECT', label: '强烈拒稿' },
  { value: 'REJECT', label: '拒稿' },
  { value: 'WEAKLY_REJECT', label: '弱拒稿' }
]

export const REJECT_REASON_OPTIONS = [
  { value: 'detailQuality', label: '论文质量或创新性不足' },
  { value: 'detailMajorRewrite', label: '需要大改，鼓励重投' },
  { value: 'detailWrongTopic', label: '主题不符，建议投其他会议' }
]

const ACCEPT_VALUES = ['STRONGLY_ACCEPT', 'ACCEPT', 'WEAKLY_ACCEPT']
const REJECT_VALUES = ['STRONGLY_REJECT', 'REJECT', 'WEAKLY_REJECT']

export function isAcceptRecommendation(value) {
  return ACCEPT_VALUES.includes(value)
}

export function isRejectRecommendation(value) {
  return REJECT_VALUES.includes(value)
}

export function labelOf(options, value) {
  const option = options.find((item) => item.value === value)
  return option ? option.label : (value || '')
}
