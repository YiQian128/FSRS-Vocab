export type ErrorInfo = {
  title: string
  message: string
  action?: string
  level?: 'info' | 'warn' | 'error'
}

const withAction = (title: string, message: string, action: string): ErrorInfo => ({
  title,
  message,
  action,
  level: 'error'
})

export const errorDictionary: Record<string, ErrorInfo> = {
  '0': { title: 'OK', message: '请求成功', level: 'info' },
  '40001': withAction('参数错误', '请检查填写内容或提交方式是否正确。', '检查表单字段与格式'),
  '41001': withAction('验证码无效', '验证码无效或已过期。', '重新获取验证码'),
  '41002': withAction('发送过于频繁', '验证码发送频率过高。', '稍后再试'),
  '41003': withAction('邮箱已注册', '该邮箱已被注册。', '直接登录或找回密码'),
  '41004': withAction('昵称占用', '该昵称已被占用。', '更换昵称'),
  '41005': withAction('用户不存在', '账号不存在。', '检查邮箱或昵称'),
  '41006': withAction('密码错误', '密码错误。', '重试或重置密码'),
  '41007': withAction('登录失效', '登录状态已过期。', '重新登录'),
  '41008': withAction('无权限', '无权限访问该资源。', '联系管理员或切换账号'),
  '41009': withAction('账号或密码错误', '账号或密码错误。', '重试或重置密码'),
  '41010': withAction('验证码发送失败', '验证码发送失败，请稍后重试。', '稍后重试'),
  '42001': withAction('词书不存在', '目标词书不存在。', '刷新词书列表'),
  '42002': withAction('单词不存在', '目标单词不存在。', '刷新后重试'),
  '42003': withAction('词书ID非法', '词书ID非法。', '检查词书选择'),
  '43001': withAction('学习批次进行中', '存在未完成的学习批次，当前设置被锁定。', '先完成或结束学习'),
  '43002': withAction('学习批次不存在', '学习批次不存在。', '重新开始学习'),
  '43003': withAction('必须先复习', '当前存在到期复习，必须先完成复习。', '开始复习'),
  '43004': withAction('没有新单词', '当前词书没有可学习的新单词。', '切换词书或等待'),
  '43005': withAction('没有到期复习', '当前没有到期复习。', '稍后再试'),
  '43006': withAction('无进行中批次', '当前没有进行中的学习批次。', '开始学习'),
  '43007': withAction('单词不属于批次', '该单词不属于当前学习批次。', '刷新后重试'),
  '43008': withAction('单词已完成', '该单词已在本批次完成。', '继续下一题'),
  '43009': withAction('未到学习时间', '学习步未到，请稍后再试。', '等待后重试'),
  '43010': withAction('评分不合法', '评分仅支持 1~4。', '重新选择评分'),
  '43011': withAction('题目不一致', '当前题目与应答不一致。', '刷新后重试'),
  '43012': withAction('requestId 缺失', 'requestId 不能为空。', '重试'),
  '43013': withAction('requestId 重复', '相同 requestId 正在处理中。', '稍后重试'),
  '43014': withAction('题目不一致', '当前题目与应答不一致。', '刷新后重试'),
  '43015': withAction('学习步骤不合法', 'learningSteps 不合法。', '检查设置'),
  '43016': withAction('重学步骤不合法', 'relearningSteps 不合法。', '检查设置'),
  '43017': withAction('提前学习窗口非法', 'learnAheadMinutes 不合法。', '检查设置'),
  '43018': withAction('FSRS 状态损坏', 'FSRS 状态数据损坏。', '重置单词进度'),
  '43019': withAction('请先完成学新词', '当前还有未完成的学新词组，请先完成或从学习页继续。', '继续学新词'),
  '43020': withAction('请先完成复习', '当前还有未完成的复习组，请先完成或从学习页继续。', '继续复习'),
  '50000': withAction('系统异常', '系统异常，请稍后重试。', '稍后重试'),
  INTERNAL_ERROR: withAction('系统异常', '服务端内部错误。', '稍后重试'),
  NOT_IMPLEMENTED: withAction('功能未实现', '当前命令未实现。', '升级版本或稍后再试'),
  WS_UNAUTHORIZED: withAction('WS 未授权', 'WebSocket 认证失败。', '重新登录'),
  WS_FORBIDDEN: withAction('WS 禁止访问', '当前会话没有权限访问该通道。', '重新登录')
}

export const getErrorInfo = (code: number | string, message?: string): ErrorInfo => {
  const key = String(code)
  const fallback: ErrorInfo = {
    title: '请求失败',
    message: message || '未知错误，请稍后再试。',
    action: '稍后重试',
    level: 'error'
  }
  const base = errorDictionary[key] || fallback
  if (!message || base.message === message) return base
  return { ...base, message }
}

export const parseFieldErrors = (message: string): Record<string, string> => {
  if (!message) return {}
  if (message.includes('Content-Type: application/json')) {
    return { _global: '请求体格式不正确，请使用 JSON 提交。' }
  }
  return message.split(';').reduce<Record<string, string>>((acc, part) => {
    const [field, reason] = part.split(':').map((s) => s.trim())
    if (field && reason) {
      acc[field] = reason
    }
    return acc
  }, {})
}
