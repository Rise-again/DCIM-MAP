import type { ContentStatus, RiskLevel } from "../../../../packages/shared/src";
import { CONTENT_STATUS_OPTIONS, RISK_LEVEL_OPTIONS } from "../../../../packages/shared/src";
import { useMemo, useState } from "react";

import type { SimulateAction } from "../app/types";
import { ActionButton } from "../components/ActionButton";
import { Badge } from "../components/Badge";
import { Card } from "../components/Card";
import { EmptyState } from "../components/EmptyState";
import { formatTime, statusLabel } from "../components/formatting";
import { DataTable, TableRow } from "../components/Table";
import type { AdminDataSet } from "../services/api";

const PAGE_SIZE = 2;
const statusOptions: Array<"all" | ContentStatus> = ["all", ...CONTENT_STATUS_OPTIONS];
const riskOptions: Array<"all" | RiskLevel> = ["all", ...RISK_LEVEL_OPTIONS];

export function ContentPage({
  contents,
  onSimulate
}: Pick<AdminDataSet, "contents"> & { onSimulate: SimulateAction }) {
  const [keyword, setKeyword] = useState("");
  const [statusFilter, setStatusFilter] = useState<"all" | ContentStatus>("all");
  const [riskFilter, setRiskFilter] = useState<"all" | RiskLevel>("all");
  const [page, setPage] = useState(1);

  const filteredContents = useMemo(() => {
    const normalizedKeyword = keyword.trim().toLowerCase();

    return contents.filter((item) => {
      const matchesKeyword =
        !normalizedKeyword ||
        [item.title, item.excerpt, item.authorAlias, item.locationLabel]
          .join(" ")
          .toLowerCase()
          .includes(normalizedKeyword);
      const matchesStatus = statusFilter === "all" || item.status === statusFilter;
      const matchesRisk = riskFilter === "all" || item.riskLevel === riskFilter;

      return matchesKeyword && matchesStatus && matchesRisk;
    });
  }, [contents, keyword, riskFilter, statusFilter]);

  const totalPages = Math.max(1, Math.ceil(filteredContents.length / PAGE_SIZE));
  const safePage = Math.min(page, totalPages);
  const pagedContents = filteredContents.slice(
    (safePage - 1) * PAGE_SIZE,
    safePage * PAGE_SIZE
  );

  function resetPage() {
    setPage(1);
  }

  return (
    <Card>
      <div className="panel-title">
        <div>
          <span>Content Review</span>
          <h2>内容审核队列</h2>
        </div>
        <em>脱敏演示数据</em>
      </div>

      <div className="filter-bar" aria-label="内容筛选">
        <label>
          <span>关键词</span>
          <input
            placeholder="搜索标题、摘要、作者"
            type="search"
            value={keyword}
            onChange={(event) => {
              setKeyword(event.target.value);
              resetPage();
            }}
          />
        </label>

        <label>
          <span>状态</span>
          <select
            value={statusFilter}
            onChange={(event) => {
              setStatusFilter(event.target.value as "all" | ContentStatus);
              resetPage();
            }}
          >
            {statusOptions.map((status) => (
              <option key={status} value={status}>
                {status === "all" ? "全部状态" : statusLabel(status)}
              </option>
            ))}
          </select>
        </label>

        <label>
          <span>风险等级</span>
          <select
            value={riskFilter}
            onChange={(event) => {
              setRiskFilter(event.target.value as "all" | RiskLevel);
              resetPage();
            }}
          >
            {riskOptions.map((risk) => (
              <option key={risk} value={risk}>
                {risk === "all" ? "全部风险" : statusLabel(risk)}
              </option>
            ))}
          </select>
        </label>
      </div>

      <div className="result-summary" role="status">
        当前展示 {pagedContents.length} 条，共匹配 {filteredContents.length} 条；筛选仅作用于脱敏演示数据。
      </div>

      {pagedContents.length > 0 ? (
        <DataTable>
          <TableRow isHead>
            <span>内容</span>
            <span>作者</span>
            <span>风险</span>
            <span>状态</span>
            <span>更新时间</span>
            <span>轻操作</span>
          </TableRow>
          {pagedContents.map((item) => (
            <TableRow key={item.id}>
              <span>
                <strong>{item.title}</strong>
                <small>{item.excerpt}</small>
              </span>
              <span>{item.authorAlias}</span>
              <Badge className={`risk-${item.riskLevel}`} status={item.riskLevel} />
              <Badge className={`status-${item.status}`} status={item.status} />
              <span>{formatTime(item.updatedAt)}</span>
              <ActionButton
                onClick={() =>
                  onSimulate(`已模拟将《${item.title}》加入复核清单，未调用真实写接口`)
                }
              >
                标记复核
              </ActionButton>
            </TableRow>
          ))}
        </DataTable>
      ) : (
        <EmptyState message="没有匹配的脱敏演示内容，请调整关键词、状态或风险筛选。" />
      )}

      <div className="pager" aria-label="内容分页">
        <button
          className="ghost-action"
          disabled={safePage <= 1}
          type="button"
          onClick={() => setPage((current) => Math.max(1, current - 1))}
        >
          上一页
        </button>
        <span>
          第 {safePage} / {totalPages} 页
        </span>
        <button
          className="ghost-action"
          disabled={safePage >= totalPages}
          type="button"
          onClick={() => setPage((current) => Math.min(totalPages, current + 1))}
        >
          下一页
        </button>
      </div>
    </Card>
  );
}
