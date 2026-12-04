// 公共前台枚举的中文标签；枚举值来自数据库 CHECK 约束。
const labels = {
  CHAIR: '会议主席',
  COMMITTEE: '程序委员会委员',
  KEYNOTE: '主题报告专家',
  HOST: '主办单位',
  CO_ORGANIZER: '协办单位',
  SESSION: '会议环节',
  ACCOMMODATION: '住宿安排',
  OTHER: '其他安排',
  GENERAL: '普通参会',
  STUDENT: '学生',
  AUTHOR: '论文作者',
  EXPERT: '评审/报告专家'
}

export function publicLabel(code) {
  return labels[code] || code || '—'
}

// 报告类型 KEYNOTE/SESSION 与日程环节 SESSION 共用“SESSION”键，
// 因此报告页用独立函数，避免把专题报告显示成“会议环节”。
export function reportTypeLabel(code) {
  if (code === 'KEYNOTE') return '主题报告'
  if (code === 'SESSION') return '专题报告'
  return code || '—'
}
