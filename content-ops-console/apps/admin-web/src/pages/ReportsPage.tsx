import type { ReportStatus, RiskLevel } from "../../../../packages/shared/src";
import { REPORT_STATUS_OPTIONS, RISK_LEVEL_OPTIONS } from "../../../../packages/shared/src";
import { useMemo, useState } from "react";

import type { SimulateAction } from "../app/types";
import { ActionButton } from "../components/ActionButton";
import { Badge } from "../components/Badge";
import { Card } from "../components/Card";
import { EmptyState } from "../components/EmptyState";
import { statusLabel } from "../components/formatting";
import type { AdminDataSet } from "../services/api";

const statusOptions: Array<"all" | ReportStatus> = ["all", ...REPORT_STATUS_OPTIONS];
const priorityOptions: Array<"all" | RiskLevel> = ["all", ...RISK_LEVEL_OPTIONS];

export function ReportsPage({
  onSimulate,
  reports
}: Pick<AdminDataSet, "reports"> & { onSimulate: SimulateAction }) {
  const [statusFilter, setStatusFilter] = useState<"all" | ReportStatus>("all");
  const [priorityFilter, setPriorityFilter] = useState<"all" | RiskLevel>("all");

  const filteredReports = useMemo(
    () =>
      reports.filter((ticket) => {
        const matchesStatus = statusFilter === "all" || ticket.status === statusFilter;
        const matchesPriority =
          priorityFilter === "all" || ticket.priority === priorityFilter;

        return matchesStatus && matchesPriority;
      }),
    [priorityFilter, reports, statusFilter]
  );

  return (
    <div className="page-stack">
      <Card>
        <div className="panel-title">
          <div>
            <span>Report Queue</span>
            <h2>举报工单筛选</h2>
          </div>
          <em>模拟处理闭环</em>
        </div>

        <div className="filter-bar compact-filter" aria-label="举报工单筛选">
          <label>
            <span>优先级</span>
            <select
              value={priorityFilter}
              onChange={(event) => setPriorityFilter(event.target.value as "all" | RiskLevel)}
            >
              {priorityOptions.map((priority) => (
                <option key={priority} value={priority}>
                  {priority === "all" ? "全部优先级" : statusLabel(priority)}
                </option>
              ))}
            </select>
          </label>

          <label>
            <span>状态</span>
            <select
              value={statusFilter}
              onChange={(event) => setStatusFilter(event.target.value as "all" | ReportStatus)}
            >
              {statusOptions.map((status) => (
                <option key={status} value={status}>
                  {status === "all" ? "全部状态" : statusLabel(status)}
                </option>
              ))}
            </select>
          </label>
        </div>

        <div className="result-summary" role="status">
          当前匹配 {filteredReports.length} 条举报工单；处理按钮只生成模拟审计，不改变真实状态。
        </div>
      </Card>

      {filteredReports.length > 0 ? (
        <div className="ticket-grid">
          {filteredReports.map((ticket) => (
            <article className="ticket-card" key={ticket.id}>
              <div className="ticket-head">
                <Badge className={`risk-${ticket.priority}`} status={ticket.priority} />
                <small>{ticket.id}</small>
              </div>
              <h2>{ticket.reason}</h2>
              <p>{ticket.summary}</p>
              <dl>
                <div>
                  <dt>处理建议</dt>
                  <dd>{ticket.handlingSuggestion}</dd>
                </div>
                <div>
                  <dt>状态</dt>
                  <dd>{statusLabel(ticket.status)}</dd>
                </div>
              </dl>
              <div className="ticket-actions">
                <ActionButton
                  onClick={() =>
                    onSimulate(`已模拟记录工单 ${ticket.id} 的跟进动作，未改变真实状态`)
                  }
                >
                  记录跟进
                </ActionButton>
              </div>
            </article>
          ))}
        </div>
      ) : (
        <EmptyState message="没有匹配的脱敏举报工单，请调整优先级或状态筛选。" />
      )}
    </div>
  );
}
