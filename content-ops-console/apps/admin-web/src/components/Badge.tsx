import { statusLabel } from "./formatting";

export function Badge({
  className = "",
  status
}: {
  className?: string;
  status: string;
}) {
  return <span className={`badge ${className}`}>{statusLabel(status)}</span>;
}
