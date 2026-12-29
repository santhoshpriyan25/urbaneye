import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, ClipboardList, Clock, FilePlus2, RotateCcw } from 'lucide-react';
import { complaintApi } from '../api/services';
import { toApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import type { CitizenDashboard as D } from '../types';
import { STATUSES } from '../types';
import { Empty, ErrorBox, PageHeader, Spinner, StatCard } from '../components/UI';
import { STATUS_COLORS, label } from '../components/Badges';
import ComplaintTable from '../components/ComplaintTable';

export default function CitizenDashboard() {
  const { user } = useAuth();
  const [d, setD] = useState<D | null>(null);
  const [error, setError] = useState('');

  useEffect(() => { complaintApi.dashboard().then(setD).catch((e) => setError(toApiError(e).message)); }, []);

  if (error) return <ErrorBox message={error} />;
  if (!d) return <Spinner />;

  return (
    <div>
      <PageHeader title={`Hello, ${user?.fullName.split(' ')[0]}`} subtitle="Here's the status of the issues you've reported"
        action={<Link to="/report" className="btn-primary"><FilePlus2 className="h-4 w-4" />Report new issue</Link>} />
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard title="Total complaints" value={d.total} icon={<ClipboardList className="h-5 w-5" />} />
        <StatCard title="Pending" value={d.pending} icon={<Clock className="h-5 w-5" />} tone="amber" />
        <StatCard title="Resolved" value={d.resolved} icon={<CheckCircle2 className="h-5 w-5" />} tone="teal" />
        <StatCard title="Reopened" value={d.reopened} icon={<RotateCcw className="h-5 w-5" />} tone="rose" />
      </div>

      <div className="card mt-6 p-5">
        <h2 className="mb-4 font-semibold text-slate-900">Status tracking</h2>
        {d.total === 0 ? <p className="text-sm text-slate-500">No complaints yet.</p> : (
          <>
            <div className="flex h-3 overflow-hidden rounded-full bg-slate-100">
              {STATUSES.map((s) => d.byStatus[s] > 0 && (
                <div key={s} style={{ width: `${(d.byStatus[s] / d.total) * 100}%`, background: STATUS_COLORS[s] }} title={`${label(s)}: ${d.byStatus[s]}`} />
              ))}
            </div>
            <div className="mt-3 flex flex-wrap gap-4 text-xs text-slate-600">
              {STATUSES.map((s) => (
                <span key={s} className="flex items-center gap-1.5"><span className="h-2.5 w-2.5 rounded-full" style={{ background: STATUS_COLORS[s] }} />{label(s)} ({d.byStatus[s]})</span>
              ))}
            </div>
          </>
        )}
      </div>

      <div className="card mt-6">
        <div className="flex items-center justify-between border-b border-slate-100 p-5">
          <h2 className="font-semibold text-slate-900">Recent complaints</h2>
          <Link to="/complaints" className="text-sm font-medium text-brand-600">View all</Link>
        </div>
        {d.recent.length === 0
          ? <Empty text="You haven't reported any issues yet." action={<Link to="/report" className="btn-primary">Report your first issue</Link>} />
          : <ComplaintTable rows={d.recent} linkPrefix="/complaints/" />}
      </div>

      {d.supported.length > 0 && (
        <div className="card mt-6">
          <div className="border-b border-slate-100 p-5">
            <h2 className="font-semibold text-slate-900">Complaints you support ("me too")</h2>
            <p className="text-xs text-slate-500">You'll see their progress here.</p>
          </div>
          <ComplaintTable rows={d.supported} linkPrefix="/complaints/" />
        </div>
      )}
    </div>
  );
}
