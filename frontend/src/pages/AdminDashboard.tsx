import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, BadgeCheck, CheckCircle2, ClipboardList, Clock, Hourglass, Siren, Timer, UserX } from 'lucide-react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { adminApi } from '../api/services';
import { toApiError } from '../api/client';
import type { AdminDashboard as D } from '../types';
import { ErrorBox, PageHeader, Spinner, StatCard } from '../components/UI';
import { IssuesMap } from '../components/MapViews';
import ComplaintTable from '../components/ComplaintTable';
import { PRIORITY_COLORS } from '../components/Badges';

export default function AdminDashboard() {
  const [d, setD] = useState<D | null>(null);
  const [error, setError] = useState('');
  useEffect(() => { adminApi.dashboard().then(setD).catch((e) => setError(toApiError(e).message)); }, []);

  if (error) return <ErrorBox message={error} />;
  if (!d) return <Spinner />;
  const cat = Object.entries(d.byCategory).map(([name, value]) => ({ name, value }));

  return (
    <div>
      <PageHeader title="Admin dashboard" subtitle="Live overview of civic complaints across the city"
        action={<Link to="/admin/complaints" className="btn-primary">Manage complaints</Link>} />
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard title="Total complaints" value={d.total} icon={<ClipboardList className="h-5 w-5" />} />
        <StatCard title="Pending" value={d.pending} icon={<Clock className="h-5 w-5" />} tone="amber" />
        <StatCard title="Resolved" value={d.resolved} icon={<CheckCircle2 className="h-5 w-5" />} tone="teal" />
        <StatCard title="High priority open" value={d.highPriority} icon={<Siren className="h-5 w-5" />} tone="rose" hint={`${d.critical} critical`} />
      </div>
      <h2 className="mb-3 mt-6 text-sm font-semibold uppercase tracking-wide text-slate-500">Accountability</h2>
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard title="Citizen-verified fixes" value={d.verifiedRate == null ? '—' : `${d.verifiedRate}%`} icon={<BadgeCheck className="h-5 w-5" />} tone="teal"
          hint={`${d.autoClosed} auto-closed as unverified`} />
        <StatCard title="Resolved within SLA" value={d.slaCompliance == null ? '—' : `${d.slaCompliance}%`} icon={<Timer className="h-5 w-5" />} tone="blue" />
        <StatCard title="Overdue right now" value={d.overdue} icon={<Hourglass className="h-5 w-5" />} tone="rose" hint="Past their resolution target" />
        <StatCard title="Unassigned open" value={d.unassigned} icon={<UserX className="h-5 w-5" />} tone="slate" hint={`Avg. ${d.avgResolutionHours} h to resolve`} />
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-5">
        <div className="card p-4 lg:col-span-3">
          <div className="mb-3 flex items-center justify-between">
            <h2 className="font-semibold text-slate-900">Geographical issue map</h2>
            <div className="flex gap-3 text-xs text-slate-500">
              {Object.entries(PRIORITY_COLORS).map(([k, v]) => <span key={k} className="flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full" style={{ background: v }} />{k}</span>)}
              <span className="flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full border-2 border-slate-900" />OVERDUE</span>
            </div>
          </div>
          <div className="h-96">{d.mapPoints.length ? <IssuesMap points={d.mapPoints} /> : <p className="py-20 text-center text-sm text-slate-500">No complaints to map yet.</p>}</div>
        </div>
        <div className="card p-4 lg:col-span-2">
          <h2 className="mb-3 font-semibold text-slate-900">Complaints by category</h2>
          <div className="h-96">
            <ResponsiveContainer>
              <BarChart data={cat} layout="vertical" margin={{ left: 20 }}>
                <CartesianGrid strokeDasharray="3 3" horizontal={false} />
                <XAxis type="number" allowDecimals={false} />
                <YAxis type="category" dataKey="name" width={100} tick={{ fontSize: 12 }} />
                <Tooltip />
                <Bar dataKey="value" name="Complaints" fill="#0d9488" radius={[0, 6, 6, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      {d.overdue > 0 && (
        <Link to="/admin/complaints?overdue=1" className="mt-6 flex items-center gap-2 rounded-lg border border-red-300 bg-red-600 p-4 text-sm font-medium text-white">
          <Hourglass className="h-5 w-5" />{d.overdue} complaint(s) have missed their resolution deadline. View them →
        </Link>
      )}

      {d.critical > 0 && (
        <Link to="/admin/complaints?priority=CRITICAL" className="mt-6 flex items-center gap-2 rounded-lg border border-red-200 bg-red-50 p-4 text-sm font-medium text-red-700">
          <AlertTriangle className="h-5 w-5" />{d.critical} critical complaint(s) need attention. View them →
        </Link>
      )}

      <div className="card mt-6">
        <div className="flex items-center justify-between border-b border-slate-100 p-5">
          <h2 className="font-semibold text-slate-900">Recent complaints</h2>
          <Link to="/admin/complaints" className="text-sm font-medium text-brand-600">View all</Link>
        </div>
        <ComplaintTable rows={d.recent} linkPrefix="/admin/complaints/" showReporter />
      </div>
    </div>
  );
}
