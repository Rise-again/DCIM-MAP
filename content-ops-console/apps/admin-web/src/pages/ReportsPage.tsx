import type { SimulateAction } from "../app/types";
import { ActionButton } from "../components/ActionButton";
import { Badge } from "../components/Badge";
import { statusLabel } from "../components/formatting";
import type { AdminDataSet } from "../services/api";

export function ReportsPage({
  onSimulate,
  reports
}: Pick<AdminDataSet, "reports"> & { onSimulate: SimulateAction }) {
  return (
    <div className="ticket-grid">
      {reports.map((ticket) => (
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
  );
}
