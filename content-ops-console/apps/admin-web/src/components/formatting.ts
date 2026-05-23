export function formatTime(value: string) {
  return new Intl.DateTimeFormat("zh-CN", {
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    month: "2-digit"
  }).format(new Date(value));
}

export function statusLabel(status: string) {
  const labels: Record<string, string> = {
    active: "活跃",
    approved: "已通过",
    degraded: "降级",
    dismissed: "已驳回",
    down: "异常",
    flagged: "需复核",
    high: "高",
    in_review: "处理中",
    limited: "限制中",
    low: "低",
    medium: "中",
    mock: "演示",
    open: "待处理",
    pending: "待审核",
    rejected: "已拒绝",
    resolved: "已解决",
    simulated: "模拟",
    success: "成功",
    suspended: "已暂停",
    up: "正常"
  };

  return labels[status] ?? status;
}
