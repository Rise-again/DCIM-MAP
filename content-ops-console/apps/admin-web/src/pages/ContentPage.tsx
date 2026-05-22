import type { SimulateAction } from "../app/types";
import { ActionButton } from "../components/ActionButton";
import { Badge } from "../components/Badge";
import { Card } from "../components/Card";
import { formatTime } from "../components/formatting";
import { DataTable, TableRow } from "../components/Table";
import type { AdminDataSet } from "../services/api";

export function ContentPage({
  contents,
  onSimulate
}: Pick<AdminDataSet, "contents"> & { onSimulate: SimulateAction }) {
  return (
    <Card>
      <div className="panel-title">
        <div>
          <span>Content Review</span>
          <h2>内容审核队列</h2>
        </div>
        <em>演示数据</em>
      </div>
      <DataTable>
        <TableRow isHead>
          <span>内容</span>
          <span>作者</span>
          <span>风险</span>
          <span>状态</span>
          <span>更新时间</span>
          <span>轻操作</span>
        </TableRow>
        {contents.map((item) => (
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
    </Card>
  );
}
