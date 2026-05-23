import { ActionButton } from "../components/ActionButton";
import { Card } from "../components/Card";
import { formatTime, statusLabel } from "../components/formatting";
import type { AdminDataSet } from "../services/api";

export function HealthPage({
  auditLogs,
  health,
  healthNotice,
  isRefreshing,
  onRefresh
}: Pick<AdminDataSet, "auditLogs" | "health"> & {
  healthNotice: string;
  isRefreshing: boolean;
  onRefresh: () => void;
}) {
  return (
    <div className="page-stack">
      <Card>
        <div className="panel-title">
          <div>
            <span>System Probe</span>
            <h2>系统健康检查</h2>
          </div>
          <div className="panel-actions">
            <em>{statusLabel(health.status)}</em>
            <ActionButton onClick={onRefresh}>
              {isRefreshing ? "刷新中" : "手动刷新"}
            </ActionButton>
          </div>
        </div>

        {healthNotice ? (
          <div
            className={health.status === "degraded" ? "state-banner warning" : "state-banner"}
            role="status"
          >
            {healthNotice}
          </div>
        ) : null}

        <div className="health-meta" aria-label="健康检查摘要">
          <div>
            <span>最近检查</span>
            <strong>{formatTime(health.checkedAt)}</strong>
          </div>
          <div>
            <span>运行模式</span>
            <strong>{health.environment}</strong>
          </div>
          <div>
            <span>服务</span>
            <strong>{health.service}</strong>
          </div>
        </div>

        <div className="probe-grid">
          {health.probes.map((probe) => (
            <article className="probe-card" key={probe.name}>
              <span className={`probe-dot status-${probe.status}`} />
              <strong>{probe.name}</strong>
              <p>{probe.detail}</p>
              <em>{statusLabel(probe.status)}</em>
            </article>
          ))}
        </div>
      </Card>

      <Card className="content-panel compact-panel">
        <div className="panel-title">
          <div>
            <span>Audit Preview</span>
            <h2>最近操作记录</h2>
          </div>
        </div>
        {auditLogs.map((log) => (
          <div className="audit-line" key={log.id}>
            <span>{log.event}</span>
            <strong>{log.requestId}</strong>
            <em>{formatTime(log.time)}</em>
          </div>
        ))}
      </Card>
    </div>
  );
}
