import type { SimulateAction } from "../app/types";
import { ActionButton } from "../components/ActionButton";
import { Badge } from "../components/Badge";
import { Card } from "../components/Card";
import { formatTime, statusLabel } from "../components/formatting";
import type { AdminDataSet } from "../services/api";

export function DashboardPage({
  auditLogs,
  dashboard,
  health,
  onSimulate,
  reports
}: Pick<AdminDataSet, "auditLogs" | "dashboard" | "health" | "reports"> & {
  onSimulate: SimulateAction;
}) {
  const openReports = reports.filter(
    (report) => !["dismissed", "resolved"].includes(report.status)
  );
  const recentAuditLogs = auditLogs.slice(0, 4);
  const trendPoints =
    dashboard.reviewTrend?.length
      ? dashboard.reviewTrend
      : [
          {
            label: "Now",
            openReports: dashboard.openReports,
            pendingReviews: dashboard.contentPending,
            riskHigh: dashboard.riskHighCount
          }
        ];
  const maxTrendValue = Math.max(
    ...trendPoints.map((point) => point.pendingReviews + point.openReports + point.riskHigh),
    1
  );
  const healthyProbeCount = health.probes.filter((probe) =>
    ["mock", "up"].includes(probe.status)
  ).length;
  const metrics = [
    {
      detail: `SLA ${dashboard.reviewSlaHours} 小时内响应`,
      hint: "Review",
      label: "待审内容",
      value: dashboard.contentPending.toString()
    },
    {
      detail: `当前展示 ${openReports.length} 个脱敏样例`,
      hint: "Reports",
      label: "开放举报",
      value: dashboard.openReports.toString()
    },
    {
      detail: "仅展示脱敏演示队列",
      hint: "Risk",
      label: "高风险内容",
      value: dashboard.riskHighCount.toString()
    },
    {
      detail: `${healthyProbeCount}/${health.probes.length} 个探针可读`,
      hint: "Health",
      label: "系统状态",
      value: statusLabel(health.status)
    }
  ];

  return (
    <div className="page-stack">
      <div className="metric-grid">
        {metrics.map((metric) => (
          <article className="metric-card" key={metric.label}>
            <span>{metric.hint}</span>
            <strong>{metric.value}</strong>
            <p>{metric.label}</p>
            <small>{metric.detail}</small>
          </article>
        ))}
      </div>

      <div className="dashboard-grid">
        <Card className="content-panel dashboard-command-card">
          <div className="panel-title">
            <div>
              <span>Overview</span>
              <h2>运营概览</h2>
            </div>
            <Badge className={`status-${health.status}`} status={health.status} />
          </div>
          <div className="command-summary">
            <div>
              <span>内容总量</span>
              <strong>{dashboard.contentTotal.toLocaleString("zh-CN")}</strong>
              <p>统一数据层返回的脱敏演示内容总量。</p>
            </div>
            <div>
              <span>用户样本</span>
              <strong>{dashboard.userTotal.toLocaleString("zh-CN")}</strong>
              <p>仅用于后台展示结构，不代表真实生产用户。</p>
            </div>
            <div>
              <span>最近同步</span>
              <strong>{formatTime(dashboard.lastUpdatedAt)}</strong>
              <p>来自 BFF/Mock 数据快照的更新时间。</p>
            </div>
          </div>
        </Card>

        <Card className="content-panel dashboard-trend-card">
          <div className="panel-title">
            <div>
              <span>Trend</span>
              <h2>风险与工单趋势</h2>
            </div>
            <em>Demo Series</em>
          </div>
          <div className="trend-chart" aria-label="脱敏演示趋势图">
            {trendPoints.map((point) => {
              const total = point.pendingReviews + point.openReports + point.riskHigh;
              return (
                <div className="trend-column" key={point.label}>
                  <div className="trend-bars">
                    <span
                      className="trend-segment pending-segment"
                      style={{ height: `${(point.pendingReviews / maxTrendValue) * 100}%` }}
                    />
                    <span
                      className="trend-segment report-segment"
                      style={{ height: `${(point.openReports / maxTrendValue) * 100}%` }}
                    />
                    <span
                      className="trend-segment risk-segment"
                      style={{ height: `${(point.riskHigh / maxTrendValue) * 100}%` }}
                    />
                  </div>
                  <strong>{total}</strong>
                  <small>{point.label}</small>
                </div>
              );
            })}
          </div>
          <div className="trend-legend">
            <span>待审</span>
            <span>举报</span>
            <span>高风险</span>
          </div>
        </Card>
      </div>

      <div className="dashboard-grid">
        <Card>
          <div className="panel-title">
            <div>
              <span>Queue</span>
              <h2>今日优先处理</h2>
            </div>
            <div className="panel-actions">
              <em>SLA {dashboard.reviewSlaHours}h</em>
              <ActionButton
                onClick={() =>
                  onSimulate("已模拟生成今日处理摘要，仅用于前端演示")
                }
              >
                生成摘要
              </ActionButton>
            </div>
          </div>
          <div className="review-list">
            {openReports.map((report) => (
              <article className="review-item" key={report.id}>
                <div>
                  <strong>{report.reason}</strong>
                  <p>{report.summary}</p>
                </div>
                <Badge className={`risk-${report.priority}`} status={report.priority} />
              </article>
            ))}
          </div>
        </Card>

        <Card className="content-panel audit-panel">
          <div className="panel-title">
            <div>
              <span>Audit</span>
              <h2>最近审计记录</h2>
            </div>
            <em>模拟/只读</em>
          </div>
          <div className="audit-feed">
            {recentAuditLogs.map((log) => (
              <article className="audit-card" key={log.id}>
                <div>
                  <strong>{log.event}</strong>
                  <p>{log.target}</p>
                </div>
                <div>
                  <Badge className={`status-${log.result}`} status={log.result} />
                  <small>{formatTime(log.time)}</small>
                </div>
              </article>
            ))}
          </div>
        </Card>
      </div>

      <Card className="content-panel dashboard-health-strip">
        <div className="panel-title">
          <div>
            <span>Service</span>
            <h2>服务健康摘要</h2>
          </div>
          <em>只读健康检查</em>
        </div>
        <div className="health-strip-grid">
          {health.probes.map((probe) => (
            <article className="health-strip-item" key={probe.name}>
              <Badge className={`status-${probe.status}`} status={probe.status} />
              <strong>{probe.name}</strong>
              <p>{probe.detail}</p>
            </article>
          ))}
        </div>
      </Card>
    </div>
  );
}
