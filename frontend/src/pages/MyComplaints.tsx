import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { complaintApi } from '../api/services';
import { toApiError } from '../api/client';
import type { ComplaintSummary, Status } from '../types';
import { STATUSES } from '../types';
import { Empty, ErrorBox, PageHeader, Spinner } from '../components/UI';
import { label } from '../components/Badges';
import ComplaintTable from '../components/ComplaintTable';

export default function MyComplaints() {
  const [rows, setRows] = useState<ComplaintSummary[] | null>(null);
  const [error, setError] = useState('');
  const [status, setStatus] = useState<Status | ''>('');
  const [q, setQ] = useState('');

  useEffect(() => { complaintApi.mine().then(setRows).catch((e) => setError(toApiError(e).message)); }, []);

  const filtered = useMemo(() => (rows ?? []).filter((r) =>
    (!status || r.status === status) &&
    (!q || `${r.title} ${r.complaintCode} ${r.categoryName}`.toLowerCase().includes(q.toLowerCase()))), [rows, status, q]);

  return (
    <div>
      <PageHeader title="My complaints" subtitle="Everything you've reported and its current status"
        action={<Link to="/report" className="btn-primary">Report issue</Link>} />
      {error && <ErrorBox message={error} />}
      <div className="card">
        <div className="flex flex-col gap-3 border-b border-slate-100 p-4 sm:flex-row">
          <input className="input sm:max-w-xs" placeholder="Search title or ID…" value={q} onChange={(e) => setQ(e.target.value)} />
          <select className="input sm:max-w-[200px]" value={status} onChange={(e) => setStatus(e.target.value as Status | '')}>
            <option value="">All statuses</option>
            {STATUSES.map((s) => <option key={s} value={s}>{label(s)}</option>)}
          </select>
        </div>
        {!rows ? <Spinner /> : filtered.length === 0 ? <Empty text="No complaints match." /> : <ComplaintTable rows={filtered} linkPrefix="/complaints/" />}
      </div>
    </div>
  );
}
