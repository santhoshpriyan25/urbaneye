import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { BadgeCheck, CheckCircle2, ClipboardList, Hourglass, Timer } from 'lucide-react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { publicApi } from '../api/services';
import { toApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import type { PublicOverview } from '../types';
import { ErrorBox, Spinner, StatCard, fmtDate } from '../components/UI';
import { GradeBadge, StatusBadge } from '../components/Badges';
import { PublicMap } from '../components/MapViews';
import { Logo } from '../components/Layout';

/** Public page: anyone can see how the city is doing. No names, emails or photos are shown. */
export default function Transparency() {
  const { user } = useAuth();
  const [d, setD] = useState<PublicOverview | null>(null);
  const [error, setError] = useState('');
  useEffect(() => { publicApi.overview().then(setD).catch((e) => setError(toApiError(e).message)); }, []);
  const home = user ? (user.role === 'ADMIN' ? '/admin' : '/dashboard') : null;

  return (
    <div className="min-h-screen bg-slate-50">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-4 sm:px-6">
          <Link to="/"><Logo /></Link>
          {home ? <Link to={home} className="btn-primary">Back to dashboard</Link> : <Link to="/register" className="btn-primary">Report an issue</Link>}
        </div>
      </header>
      <main className="mx-auto max-w-7xl p-4 sm:p-6">
        <h1 className="text-2xl font-bold text-slate-900">Public transparency dashboard</h1>
        <p className="mt-1 text-sm text-slate-500">Live, anonymous view of every civic complaint in the city and how fast departments fix them.{d ? ` Updated ${fmtDate(d.generatedAt)}.` : ''}</p>
        {error && <div className="mt-4"><ErrorBox message={error} /></div>}
        {!d ? (!error && <Spinner />) : (
          <>
            <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
              <StatCard title="Complaints reported" value={d.total} icon={<ClipboardList className="h-5 w-5" />} />
              <StatCard title="Resolved" value={d.resolved} icon={<CheckCircle2 className="h-5 w-5" />} tone="teal" hint={`${d.open} still open`} />
              <StatCard title="Citizen-verified fixes" value={d.verifiedRate == null ? '—' : `${d.verifiedRate}%`} icon={<BadgeCheck className="h-5 w-5" />} tone="teal" />
              <StatCard title="Fixed on time" value={d.slaCompliance == null ? '—' : `${d.slaCompliance}%`} icon={<Timer className="h-5 w-5" />} tone="blue" hint={`Avg. ${d.avgResolutionHours} h`} />
              <StatCard title="Overdue now" value={d.overdue} icon={<Hourglass className="h-5 w-5" />} tone="rose" />
            </div>

            <div className="mt-6 grid gap-6 lg:grid-cols-5">
              <div className="card p-4 lg:col-span-3">
                <h2 className="mb-3 font-semibold text-slate-900">Issue map</h2>
                <div className="h-96">{d.points.length ? <PublicMap points={d.points} /> : <p className="py-20 text-center text-sm text-slate-500">No complaints yet.</p>}</div>
              </div>
              <div className="card p-4 lg:col-span-2">
                <h2 className="mb-3 font-semibold text-slate-900">Department grades</h2>
                {d.departments.length === 0 ? <p className="text-sm text-slate-500">No departments have handled complaints yet.</p> : (
                  <ul className="space-y-3">
                    {d.departments.map((x) => (
                      <li key={x.name} className="flex items-center gap-3 rounded-lg border border-slate-100 p-3">
                        <GradeBadge grade={x.grade} />
                        <div className="min-w-0 flex-1">
                          <p className="truncate text-sm font-medium text-slate-900">{x.name}</p>
                          <p className="text-xs text-slate-500">{x.resolved} resolved · on time {x.slaCompliance == null ? '—' : `${x.slaCompliance}%`} · rating {x.avgRating ?? '—'}</p>
                        </div>
                        <span className="text-sm font-semibold text-slate-700">{x.score ?? ''}</span>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </div>

            <div className="mt-6 grid gap-6 lg:grid-cols-2">
              <div className="card p-5">
                <h2 className="mb-4 font-semibold text-slate-900">Complaints by category</h2>
                <div className="h-64">
                  <ResponsiveContainer>
                    <BarChart data={Object.entries(d.byCategory).map(([name, value]) => ({ name, value }))}>
                      <CartesianGrid strokeDasharray="3 3" vertical={false} /><XAxis dataKey="name" tick={{ fontSize: 11 }} /><YAxis allowDecimals={false} /><Tooltip />
                      <Bar dataKey="value" name="Complaints" fill="#2563eb" radius={[6, 6, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </div>
              <div className="card p-5">
                <h2 className="mb-3 font-semibold text-slate-900">Latest complaints</h2>
                <ul className="divide-y divide-slate-100">
                  {d.points.slice(0, 8).map((p) => (
                    <li key={p.complaintCode} className="flex items-center justify-between gap-2 py-2 text-sm">
                      <span className="min-w-0"><span className="block truncate font-medium text-slate-900">{p.title}</span>
                        <span className="text-xs text-slate-500">{p.complaintCode} · {p.categoryName} · {fmtDate(p.createdAt)}</span></span>
                      <span className="flex shrink-0 items-center gap-1">{p.overdue && <span className="rounded-full bg-red-600 px-2 py-0.5 text-xs font-semibold text-white">Overdue</span>}<StatusBadge status={p.status} /></span>
                    </li>
                  ))}
                </ul>
              </div>
            </div>
          </>
        )}
      </main>
    </div>
  );
}
