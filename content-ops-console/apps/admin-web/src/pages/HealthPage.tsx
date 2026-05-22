import type { SimulateAction } from "../app/types";
import { ActionButton } from "../components/ActionButton";
import { Card } from "../components/Card";
import { formatTime, statusLabel } from "../components/formatting";
import type { AdminDataSet } from "../services/api";

export function HealthPage({
  auditLogs,
  health,
  onSimulate
}: Pick<AdminDataSet, "auditLogs" | "health"> & {
  onSimulate: SimulateAction;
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
            <ActionButton
              onClick={() =>
                onSimulate("已模拟刷新健康状态；真实健康检查仍由 BFF 的只读接口负责")
              }
            >
              模拟刷新
            </ActionButton>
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
