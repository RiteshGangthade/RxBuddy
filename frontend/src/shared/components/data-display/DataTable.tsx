import { type ReactNode } from 'react';
import { Spinner } from '../feedback/Spinner';
import { EmptyState } from './EmptyState';
import './DataTable.css';

interface Column<T> {
  key: string;
  label: string;
  render?: (row: T) => ReactNode;
}

interface DataTableProps<T> {
  columns: Column<T>[];
  data: T[];
  loading?: boolean;
  emptyMessage?: string;
  rowKey?: (row: T, index: number) => string | number;
  className?: string;
}

export function DataTable<T extends Record<string, unknown>>({
  columns,
  data,
  loading = false,
  emptyMessage = 'No data found',
  rowKey,
  className = '',
}: DataTableProps<T>) {
  if (loading) {
    return (
      <div className="data-table__loading">
        <Spinner size="lg" />
      </div>
    );
  }

  if (data.length === 0) {
    return <EmptyState title={emptyMessage} />;
  }

  return (
    <div className={`data-table__wrapper ${className}`.trim()}>
      <table className="data-table">
        <thead className="data-table__head">
          <tr>
            {columns.map((col) => (
              <th key={col.key} className="data-table__th">
                {col.label}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="data-table__body">
          {data.map((row, index) => (
            <tr
              key={rowKey ? rowKey(row, index) : index}
              className="data-table__row"
            >
              {columns.map((col) => (
                <td key={col.key} className="data-table__td">
                  {col.render
                    ? col.render(row)
                    : (row[col.key] as ReactNode) ?? '-'}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
