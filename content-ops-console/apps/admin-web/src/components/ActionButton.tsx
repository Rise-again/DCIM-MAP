import type { ReactNode } from "react";

export function ActionButton({
  children,
  className = "",
  onClick
}: {
  children: ReactNode;
  className?: string;
  onClick: () => void;
}) {
  return (
    <button className={`table-action ${className}`} type="button" onClick={onClick}>
      {children}
    </button>
  );
}
