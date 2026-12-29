import { Link } from 'react-router-dom';
import { ImageIcon, ThumbsUp } from 'lucide-react';
import type { ComplaintSummary } from '../types';
import { AutoClosedBadge, PriorityBadge, SlaBadge, StatusBadge } from './Badges';
import { fmtDate } from './UI';
import { fileUrl } from '../api/client';

export default function ComplaintTable({ rows, linkPrefix, showReporter = false }: { rows: ComplaintSummary[]; linkPrefix: string; showReporter?: boolean }) {
  return (
    <div className="overflow-x-auto">
      <table className="min-w-full text-sm">
        <thead className="border-b border-slate-200 text-left text-xs uppercase tracking-wide text-slate-500">
          <tr>
            <th className="px-4 py-3">Complaint</th>
            <th className="px-4 py-3">Category</th>
            <th className="px-4 py-3">Status</th>
            <th className="px-4 py-3">Priority</th>
            {showReporter && <th className="px-4 py-3">Department</th>}
            <th className="px-4 py-3">Reported</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100">
          {rows.map((c) => (
            <tr key={c.id} className="hover:bg-slate-50">
              <td className="px-4 py-3">
                <Link to={`${linkPrefix}${c.id}`} className="flex items-center gap-3">
                  {c.thumbnailUrl ? <img src={fileUrl(c.thumbnailUrl)} alt="" className="h-10 w-10 rounded-md object-cover" />
                    : <span className="flex h-10 w-10 items-center justify-center rounded-md bg-slate-100"><ImageIcon className="h-4 w-4 text-slate-400" /></span>}
                  <span>
                    <span className="block font-medium text-slate-900 hover:text-brand-600">{c.title}</span>
                    <span className="flex items-center gap-2 text-xs text-slate-500">{c.complaintCode}{showReporter ? ` · ${c.reporterName}` : ''}
                      {c.supportCount > 0 && <span className="inline-flex items-center gap-0.5 text-brand-600"><ThumbsUp className="h-3 w-3" />{c.supportCount}</span>}</span>
                  </span>
                </Link>
              </td>
              <td className="px-4 py-3 text-slate-600">{c.categoryName}</td>
              <td className="px-4 py-3">
                <div className="flex flex-col items-start gap-1">
                  <StatusBadge status={c.status} />
                  {c.autoClosed ? <AutoClosedBadge /> : <SlaBadge dueAt={c.dueAt} overdue={c.overdue} status={c.status} />}
                </div>
              </td>
              <td className="px-4 py-3"><PriorityBadge priority={c.priority} /></td>
              {showReporter && <td className="px-4 py-3 text-slate-600">{c.departmentName ?? <span className="text-amber-600">Unassigned</span>}</td>}
              <td className="whitespace-nowrap px-4 py-3 text-slate-500">{fmtDate(c.createdAt)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
