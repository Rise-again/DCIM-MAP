import type { ReactNode } from "react";

export function DataTable({ children }: { children: ReactNode }) {
  return <div className="data-table">{children}</div>;
}

export function TableRow({
  children,
  isHead = false
}: {
  children: ReactNode;
  isHead?: boolean;
}) {
  return <div className={isHead ? "table-row table-head" : "table-row"}>{children}</div>;
}
