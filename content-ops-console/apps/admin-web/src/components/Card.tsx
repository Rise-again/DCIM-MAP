import type { ReactNode } from "react";

export function Card({
  children,
  className = "content-panel"
}: {
  children: ReactNode;
  className?: string;
}) {
  return <section className={className}>{children}</section>;
}
