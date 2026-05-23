import type { AdminUser, UserStatus } from "../../../../packages/shared/src";
import { USER_STATUS_OPTIONS } from "../../../../packages/shared/src";
import { useMemo, useState } from "react";

import type { SimulateAction } from "../app/types";
import { ActionButton } from "../components/ActionButton";
import { Badge } from "../components/Badge";
import { Card } from "../components/Card";
import { EmptyState } from "../components/EmptyState";
import { formatTime, statusLabel } from "../components/formatting";
import type { AdminDataSet } from "../services/api";

const statusOptions: Array<"all" | UserStatus> = ["all", ...USER_STATUS_OPTIONS];

export function UsersPage({
  onSimulate,
  users
}: Pick<AdminDataSet, "users"> & { onSimulate: SimulateAction }) {
  const [statusFilter, setStatusFilter] = useState<"all" | UserStatus>("all");
  const [riskTagFilter, setRiskTagFilter] = useState("all");
  const [selectedUser, setSelectedUser] = useState<AdminUser | null>(users[0] ?? null);

  const riskTagOptions = useMemo(
    () => Array.from(new Set(users.flatMap((user) => user.riskTags))),
    [users]
  );

  const filteredUsers = useMemo(
    () =>
      users.filter((user) => {
        const matchesStatus = statusFilter === "all" || user.accountStatus === statusFilter;
        const matchesRiskTag =
          riskTagFilter === "all" || user.riskTags.includes(riskTagFilter);

        return matchesStatus && matchesRiskTag;
      }),
    [riskTagFilter, statusFilter, users]
  );

  const visibleSelectedUser =
    selectedUser && filteredUsers.some((user) => user.id === selectedUser.id)
      ? selectedUser
      : (filteredUsers[0] ?? null);

  return (
    <div className="page-stack">
      <Card>
        <div className="panel-title">
          <div>
            <span>User Ops</span>
            <h2>脱敏用户列表</h2>
          </div>
          <em>无真实隐私</em>
        </div>

        <div className="filter-bar compact-filter" aria-label="用户筛选">
          <label>
            <span>账号状态</span>
            <select
              value={statusFilter}
              onChange={(event) => setStatusFilter(event.target.value as "all" | UserStatus)}
            >
              {statusOptions.map((status) => (
                <option key={status} value={status}>
                  {status === "all" ? "全部状态" : statusLabel(status)}
                </option>
              ))}
            </select>
          </label>

          <label>
            <span>风险标签</span>
            <select
              value={riskTagFilter}
              onChange={(event) => setRiskTagFilter(event.target.value)}
            >
              <option value="all">全部标签</option>
              {riskTagOptions.map((tag) => (
                <option key={tag} value={tag}>
                  {tag}
                </option>
              ))}
            </select>
          </label>
        </div>

        <div className="result-summary" role="status">
          当前匹配 {filteredUsers.length} 个脱敏用户；详情只展示演示字段，不执行真实账号操作。
        </div>
      </Card>

      {filteredUsers.length > 0 ? (
        <div className="user-grid">
          {filteredUsers.map((user) => (
            <article
              className={user.id === visibleSelectedUser?.id ? "user-card active" : "user-card"}
              key={user.id}
            >
              <div className="avatar-mark">{user.displayName.slice(-2)}</div>
              <div>
                <strong>{user.displayName}</strong>
                <p>{user.maskedPhone}</p>
              </div>
              <Badge className={`status-${user.accountStatus}`} status={user.accountStatus} />
              <small>{user.riskTags.join(" / ")}</small>
              <ActionButton
                className="user-action"
                onClick={() => {
                  setSelectedUser(user);
                  onSimulate(`已模拟查看 ${user.displayName} 的风险标签，不触发封禁或限制`);
                }}
              >
                查看详情
              </ActionButton>
            </article>
          ))}
        </div>
      ) : (
        <EmptyState message="没有匹配的脱敏用户，请调整账号状态或风险标签筛选。" />
      )}

      {visibleSelectedUser ? (
        <Card className="content-panel user-detail-card">
          <div className="panel-title">
            <div>
              <span>User Detail</span>
              <h2>{visibleSelectedUser.displayName}</h2>
            </div>
            <Badge
              className={`status-${visibleSelectedUser.accountStatus}`}
              status={visibleSelectedUser.accountStatus}
            />
          </div>

          <div className="detail-grid">
            <div>
              <span>脱敏用户 ID</span>
              <strong>{visibleSelectedUser.id}</strong>
            </div>
            <div>
              <span>脱敏手机号</span>
              <strong>{visibleSelectedUser.maskedPhone}</strong>
            </div>
            <div>
              <span>内容数</span>
              <strong>{visibleSelectedUser.contentCount}</strong>
            </div>
            <div>
              <span>举报相关数</span>
              <strong>{visibleSelectedUser.reportCount}</strong>
            </div>
            <div>
              <span>注册时间</span>
              <strong>{formatTime(visibleSelectedUser.createdAt)}</strong>
            </div>
            <div>
              <span>最近活跃</span>
              <strong>{formatTime(visibleSelectedUser.lastActiveAt)}</strong>
            </div>
          </div>

          <div className="tag-list" aria-label="风险标签">
            {visibleSelectedUser.riskTags.map((tag) => (
              <span className="badge" key={tag}>
                {tag}
              </span>
            ))}
          </div>

          <p className="detail-note">
            当前详情为脱敏演示视图；本轮不提供真实封禁、限制或账号状态写操作。
          </p>
        </Card>
      ) : null}
    </div>
  );
}
