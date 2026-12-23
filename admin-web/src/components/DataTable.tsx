import React from "react";

export interface Column<T> {
  key: string;
  header: string;
  align?: "left" | "right";
  render: (row: T) => React.ReactNode;
}

interface DataTableProps<T> {
  columns: Column<T>[];
  data: T[];
  keyExtractor: (row: T) => string;
  emptyMessage?: string;
  onRowClick?: (row: T) => void;
}

export function DataTable<T>({
  columns,
  data,
  keyExtractor,
  emptyMessage = "No records found.",
  onRowClick,
}: DataTableProps<T>) {
  if (data.length === 0) {
    return (
      <div className="bg-zf-card dark:bg-zf-card border border-zf-border dark:border-zf-border rounded-xl p-10 text-center">
        <p className="text-sm text-zf-muted dark:text-zf-muted">
          {emptyMessage}
        </p>
      </div>
    );
  }

  return (
    <div className="bg-zf-card dark:bg-zf-card border border-zf-border dark:border-zf-border rounded-xl overflow-hidden shadow-xs dark:shadow-none">
      <div className="overflow-x-auto">
        <table className="w-full text-left border-collapse">
          <thead>
            <tr className="border-b border-zf-border dark:border-zf-border bg-zf-background-secondary dark:bg-zf-background-secondary">
              {columns.map((col) => (
                <th
                  key={col.key}
                  className={`px-4 py-3 text-[11px] font-mono uppercase tracking-wider text-zf-muted dark:text-zf-muted font-medium ${
                    col.align === "right" ? "text-right" : "text-left"
                  }`}
                >
                  {col.header}
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="divide-y divide-zf-border dark:divide-zf-border">
            {data.map((row) => (
              <tr
                key={keyExtractor(row)}
                onClick={onRowClick ? () => onRowClick(row) : undefined}
                className={
                  onRowClick
                    ? "hover:bg-zf-background-secondary dark:hover:bg-zf-elevated cursor-pointer transition-colors"
                    : "hover:bg-zf-background-secondary/70 dark:hover:bg-zf-elevated transition-colors"
                }
              >
                {columns.map((col) => (
                  <td
                    key={col.key}
                    className={`px-4 py-3 text-[13px] text-zf-text dark:text-zf-secondary-text ${
                      col.align === "right" ? "text-right" : "text-left"
                    }`}
                  >
                    {col.render(row)}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
