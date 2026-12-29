import type { HistoryItem } from '../types';
import { StatusBadge } from './Badges';
import { fmtDate } from './UI';

export default function Timeline({ items }: { items: HistoryItem[] }) {
  return (
    <ol className="relative ml-2 border-l-2 border-slate-200">
      {items.map((h) => (
        <li key={h.id} className="mb-5 ml-5">
          <span className="absolute -left-[7px] mt-1.5 h-3 w-3 rounded-full border-2 border-white bg-teal-500" />
          <div className="flex flex-wrap items-center gap-2">
            {h.fromStatus && h.fromStatus !== h.toStatus && <><StatusBadge status={h.fromStatus} /><span className="text-slate-400">→</span></>}
            <StatusBadge status={h.toStatus} />
          </div>
          {h.remark && <p className="mt-1 text-sm text-slate-700">{h.remark}</p>}
          <p className="mt-0.5 text-xs text-slate-500">{h.updatedBy} ({h.updatedByRole === 'ADMIN' ? 'Admin' : 'Citizen'}) · {fmtDate(h.createdAt)}</p>
        </li>
      ))}
    </ol>
  );
}
