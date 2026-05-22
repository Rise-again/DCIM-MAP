import type { SimulateAction } from "../app/types";
import { ActionButton } from "../components/ActionButton";
import { Badge } from "../components/Badge";
import { Card } from "../components/Card";
import type { AdminDataSet } from "../services/api";

export function DashboardPage({
  dashboard,
  onSimulate,
  reports
}: Pick<AdminDataSet, "dashboard" | "reports"> & {
  onSimulate: SimulateAction;
}) {
  const metrics = [
    ["内容总量", dashboard.contentTotal.toLocaleString("zh-CN"), "Content"],
    ["待审核", dashboard.contentPending.toString(), "Pending"],
    ["待处理举报", dashboard.openReports.toString(), "Reports"],
    ["高风险内容", dashboard.riskHighCount.toString(), "Risk"]
  ];

  return (
    <div className="page-stack">
      <div className="metric-grid">
        {metrics.map(([label, value, hint]) => (
          <article className="metric-card" key={label}>
            <span>{hint}</span>
            <strong>{value}</strong>
            <p>{label}</p>
          </article>
        ))}
      </div>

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
          {reports.map((report) => (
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
    </div>
  );
}
