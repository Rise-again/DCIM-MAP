import type { SimulateAction } from "../app/types";
import { ActionButton } from "../components/ActionButton";
import { Badge } from "../components/Badge";
import { Card } from "../components/Card";
import type { AdminDataSet } from "../services/api";

export function UsersPage({
  onSimulate,
  users
}: Pick<AdminDataSet, "users"> & { onSimulate: SimulateAction }) {
  return (
    <Card>
      <div className="panel-title">
        <div>
          <span>User Ops</span>
          <h2>脱敏用户列表</h2>
        </div>
        <em>无真实隐私</em>
      </div>
      <div className="user-grid">
        {users.map((user) => (
          <article className="user-card" key={user.id}>
            <div className="avatar-mark">{user.displayName.slice(-2)}</div>
            <div>
              <strong>{user.displayName}</strong>
              <p>{user.maskedPhone}</p>
            </div>
            <Badge
              className={`status-${user.accountStatus}`}
              status={user.accountStatus}
            />
            <small>{user.riskTags.join(" / ")}</small>
            <ActionButton
              className="user-action"
              onClick={() =>
                onSimulate(`已模拟查看 ${user.displayName} 的风险标签，不触发封禁或限制`)
              }
            >
              查看标签
            </ActionButton>
          </article>
        ))}
      </div>
    </Card>
  );
}
