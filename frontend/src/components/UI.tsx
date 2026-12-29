import type { ReactNode } from 'react';
import { AlertCircle, Loader2, Inbox } from 'lucide-react';

export function StatCard({ title, value, icon, tone = 'blue', hint }: { title: string; value: ReactNode; icon: ReactNode; tone?: 'blue' | 'teal' | 'amber' | 'rose' | 'slate'; hint?: string }) {
  const tones = {
    blue: 'bg-brand-50 text-brand-600', teal: 'bg-teal-50 text-teal-600', amber: 'bg-amber-50 text-amber-600',
    rose: 'bg-rose-50 text-rose-600', slate: 'bg-slate-100 text-slate-600',
  };
  return (
    <div className="card p-5">
      <div className="flex items-center justify-between">
        <p className="text-sm font-medium text-slate-500">{title}</p>
        <span className={`rounded-lg p-2 ${tones[tone]}`}>{icon}</span>
      </div>
      <p className="mt-3 text-3xl font-bold text-slate-900">{value}</p>
      {hint && <p className="mt-1 text-xs text-slate-500">{hint}</p>}
    </div>
  );
}

export function Spinner({ text = 'Loading…' }: { text?: string }) {
  return <div className="flex items-center justify-center gap-2 py-16 text-slate-500"><Loader2 className="h-5 w-5 animate-spin" />{text}</div>;
}

export function ErrorBox({ message }: { message: string }) {
  return <div className="flex items-start gap-2 rounded-lg border border-rose-200 bg-rose-50 p-3 text-sm text-rose-700"><AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />{message}</div>;
}

export function Empty({ text, action }: { text: string; action?: ReactNode }) {
  return <div className="flex flex-col items-center gap-3 py-14 text-slate-500"><Inbox className="h-10 w-10 text-slate-300" /><p>{text}</p>{action}</div>;
}

export function PageHeader({ title, subtitle, action }: { title: string; subtitle?: string; action?: ReactNode }) {
  return (
    <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">{title}</h1>
        {subtitle && <p className="mt-1 text-sm text-slate-500">{subtitle}</p>}
      </div>
      {action}
    </div>
  );
}

export const fmtDate = (s: string | null | undefined) =>
  s ? new Date(s).toLocaleString(undefined, { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' }) : '—';
