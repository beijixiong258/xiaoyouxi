import type { DeskActivity } from './types'

export function statusName(activity: DeskActivity) {
  return activity.kind === 'WORK' ? '工作' : '休闲'
}

// 快照带服务器时间，倒计时随本机计时器前进，不用每秒向全楼推送。
export function remaining(activity: DeskActivity, now: number) {
  const seconds = Math.max(0, Math.ceil((activity.endsAt - now) / 1000))
  if (seconds < 60) return seconds + ' 秒'
  const minutes = Math.ceil(seconds / 60)
  if (minutes < 60) return minutes + ' 分钟'
  const rest = minutes % 60
  return Math.floor(minutes / 60) + ' 小时' + (rest ? ' ' + rest + ' 分' : '')
}
