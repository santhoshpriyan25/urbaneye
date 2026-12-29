import type { Priority, Status } from '../types';

const statusStyle: Record<Status, string> = {
  SUBMITTED: 'bg-slate-100 text-slate-700 ring-slate-200',
  UNDER_REVIEW: 'bg-amber-50 text-amber-700 ring-amber-200',
  ASSIGNED: 'bg-indigo-50 text-indigo-700 ring-indigo-200',
  IN_PROGRESS: 'bg-blue-50 text-blue-700 ring-blue-200',
  RESOLVED: 'bg-teal-50 text-teal-700 ring-teal-200',
  REOPENED: 'bg-rose-50 text-rose-700 ring-rose-200',
};

const priorityStyle: Record<Priority, string> = {
  LOW: 'bg-slate-100 text-slate-600 ring-slate-200',
  MEDIUM: 'bg-sky-50 text-sky-700 ring-sky-200',
  HIGH: 'bg-orange-50 text-orange-700 ring-orange-200',
  CRITICAL: 'bg-red-600 text-white ring-red-600',
};

export const label = (s: string) => s.replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, (c) => c.toUpperCase());

export function StatusBadge({ status }: { status: Status }) {
  return <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ${statusStyle[status]}`}>{label(status)}</span>;
}

export function PriorityBadge({ priority }: { priority: Priority }) {
  return <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ${priorityStyle[priority]}`}>{label(priority)}</span>;
}

export const STATUS_COLORS: Record<string, string> = {
  SUBMITTED: '#64748b', UNDER_REVIEW: '#f59e0b', ASSIGNED: '#6366f1', IN_PROGRESS: '#2563eb', RESOLVED: '#0d9488', REOPENED: '#e11d48',
};
export const PRIORITY_COLORS: Record<string, string> = { LOW: '#94a3b8', MEDIUM: '#0ea5e9', HIGH: '#f97316', CRITICAL: '#dc2626' };

/** Shows the SLA state: "Overdue", "Due in 5 h", "On time" / "Late" for resolved complaints. */
export function SlaBadge({ dueAt, overdue, status, slaBreached }: { dueAt: string | null; overdue: boolean; status: Status; slaBreached?: boolean }) {
  if (!dueAt) return null;
  if (status === 'RESOLVED') {
    return slaBreached
      ? <span className="inline-flex items-center rounded-full bg-orange-50 px-2.5 py-0.5 text-xs font-semibold text-orange-700 ring-1 ring-orange-200">Resolved late</span>
      : <span className="inline-flex items-center rounded-full bg-teal-50 px-2.5 py-0.5 text-xs font-semibold text-teal-700 ring-1 ring-teal-200">Within SLA</span>;
  }
  if (overdue) return <span className="inline-flex items-center rounded-full bg-red-600 px-2.5 py-0.5 text-xs font-semibold text-white ring-1 ring-red-600">Overdue {timeLeft(dueAt)}</span>;
  return <span className="inline-flex items-center rounded-full bg-slate-50 px-2.5 py-0.5 text-xs font-semibold text-slate-600 ring-1 ring-slate-200">Due in {timeLeft(dueAt)}</span>;
}

export function timeLeft(iso: string) {
  const ms = Math.abs(new Date(iso).getTime() - Date.now());
  const m = Math.round(ms / 60000);
  if (m < 60) return `${m} min`;
  const h = Math.round(m / 60);
  if (h < 48) return `${h} h`;
  return `${Math.round(h / 24)} days`;
}

export function AutoClosedBadge() {
  return <span className="inline-flex items-center rounded-full bg-amber-50 px-2.5 py-0.5 text-xs font-semibold text-amber-800 ring-1 ring-amber-200">Unverified</span>;
}

export const GRADE_COLORS: Record<string, string> = {
  A: 'bg-teal-600 text-white', B: 'bg-teal-100 text-teal-800', C: 'bg-amber-100 text-amber-800',
  D: 'bg-orange-100 text-orange-800', E: 'bg-red-600 text-white', 'N/A': 'bg-slate-100 text-slate-500',
};

export function GradeBadge({ grade }: { grade: string }) {
  return <span className={`inline-flex h-8 w-8 items-center justify-center rounded-lg text-sm font-bold ${GRADE_COLORS[grade] ?? GRADE_COLORS['N/A']}`}>{grade}</span>;
}
