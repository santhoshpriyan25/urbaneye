import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { ChevronLeft, ChevronRight, Copy, Search } from 'lucide-react';
import { adminApi, metaApi, type ComplaintFilters } from '../api/services';
import { toApiError } from '../api/client';
import type { Category, ComplaintSummary, Department, DuplicateGroup, Page, Priority, Status } from '../types';
import { PRIORITIES, STATUSES } from '../types';
import { Empty, ErrorBox, PageHeader, Spinner } from '../components/UI';
import { label } from '../components/Badges';
import ComplaintTable from '../components/ComplaintTable';

export default function ManageComplaints() {
  const [params] = useSearchParams();
  const [cats, setCats] = useState<Category[]>([]);
  const [depts, setDepts] = useState<Department[]>([]);
  const [f, setF] = useState<ComplaintFilters>({ status: '', categoryId: '', priority: (params.get('priority') as Priority) ?? '', departmentId: '', q: '', overdue: params.get('overdue') === '1', page: 0, size: 15, sort: params.get('overdue') === '1' ? 'due' : 'newest' });
  const [q, setQ] = useState('');
  const [data, setData] = useState<Page<ComplaintSummary> | null>(null);
  const [error, setError] = useState('');
  const [tab, setTab] = useState<'all' | 'dups'>('all');
  const [groups, setGroups] = useState<DuplicateGroup[] | null>(null);

  useEffect(() => {
    metaApi.categories().then(setCats).catch(() => undefined);
    metaApi.departments().then(setDepts).catch(() => undefined);
  }, []);

  useEffect(() => {
    setData(null);
    adminApi.list(f).then(setData).catch((e) => setError(toApiError(e).message));
  }, [f]);

  useEffect(() => {
    if (tab === 'dups' && groups === null) adminApi.duplicateGroups().then(setGroups).catch((e) => setError(toApiError(e).message));
  }, [tab, groups]);

  const upd = (patch: Partial<ComplaintFilters>) => setF({ ...f, ...patch, page: patch.page ?? 0 });

  return (
    <div>
      <PageHeader title="Manage complaints" subtitle="Filter, prioritise, assign and resolve" />
      {error && <div className="mb-4"><ErrorBox message={error} /></div>}
      <div className="mb-4 flex gap-2">
        <button className={tab === 'all' ? 'btn-primary' : 'btn-outline'} onClick={() => setTab('all')}>All complaints</button>
        <button className={tab === 'dups' ? 'btn-primary' : 'btn-outline'} onClick={() => setTab('dups')}><Copy className="h-4 w-4" />Possible duplicates</button>
      </div>

      {tab === 'all' ? (
        <div className="card">
          <div className="grid gap-3 border-b border-slate-100 p-4 sm:grid-cols-2 lg:grid-cols-6">
            <form className="relative lg:col-span-2" onSubmit={(e) => { e.preventDefault(); upd({ q }); }}>
              <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
              <input className="input pl-9" placeholder="Search title, ID, address… (Enter)" value={q} onChange={(e) => setQ(e.target.value)} />
            </form>
            <select className="input" value={f.status} onChange={(e) => upd({ status: e.target.value as Status | '' })}>
              <option value="">All statuses</option>{STATUSES.map((s) => <option key={s} value={s}>{label(s)}</option>)}
            </select>
            <select className="input" value={f.categoryId} onChange={(e) => upd({ categoryId: e.target.value ? Number(e.target.value) : '' })}>
              <option value="">All categories</option>{cats.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
            <select className="input" value={f.priority} onChange={(e) => upd({ priority: e.target.value as Priority | '' })}>
              <option value="">All priorities</option>{PRIORITIES.map((p) => <option key={p} value={p}>{label(p)}</option>)}
            </select>
            <select className="input" value={f.sort} onChange={(e) => upd({ sort: e.target.value })}>
              <option value="newest">Newest first</option><option value="oldest">Oldest first</option><option value="priority">Highest priority</option>
              <option value="due">Deadline (soonest)</option><option value="support">Most supported</option>
            </select>
            <label className="flex items-center gap-2 rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-700">
              <input type="checkbox" checked={!!f.overdue} onChange={(e) => upd({ overdue: e.target.checked })} />Overdue only
            </label>
            <select className="input lg:col-span-2" value={f.departmentId} onChange={(e) => upd({ departmentId: e.target.value ? Number(e.target.value) : '' })}>
              <option value="">All departments</option>{depts.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
            </select>
          </div>
          {!data ? <Spinner /> : data.content.length === 0 ? <Empty text="No complaints match these filters." /> : (
            <>
              <ComplaintTable rows={data.content} linkPrefix="/admin/complaints/" showReporter />
              <div className="flex items-center justify-between border-t border-slate-100 p-4 text-sm text-slate-600">
                <span>{data.totalElements} complaint(s) · page {data.number + 1} of {Math.max(data.totalPages, 1)}</span>
                <div className="flex gap-2">
                  <button className="btn-outline py-1.5" disabled={data.number === 0} onClick={() => upd({ page: data.number - 1 })}><ChevronLeft className="h-4 w-4" /></button>
                  <button className="btn-outline py-1.5" disabled={data.number + 1 >= data.totalPages} onClick={() => upd({ page: data.number + 1 })}><ChevronRight className="h-4 w-4" /></button>
                </div>
              </div>
            </>
          )}
        </div>
      ) : (
        <div className="space-y-4">
          <p className="text-sm text-slate-500">Same category, within 150 m and reported within 7 days of each other. Review and mark duplicates manually.</p>
          {groups === null ? <Spinner /> : groups.length === 0 ? <div className="card"><Empty text="No potential duplicates found." /></div> : groups.map((g) => (
            <div key={g.complaint.id} className="card p-5">
              <Link to={`/admin/complaints/${g.complaint.id}`} className="font-semibold text-brand-700">{g.complaint.complaintCode} · {g.complaint.title}</Link>
              <p className="text-xs text-slate-500">{g.complaint.categoryName} · {label(g.complaint.status)}</p>
              <ul className="mt-3 space-y-2">
                {g.candidates.map((c) => (
                  <li key={c.id} className="flex flex-wrap items-center justify-between gap-2 rounded-lg bg-amber-50 p-3 text-sm">
                    <span><Link to={`/admin/complaints/${c.id}`} className="font-medium text-brand-700">{c.complaintCode}</Link> · {c.title}</span>
                    <span className="text-xs text-slate-600">{Math.round(c.distanceMeters)} m · {c.hoursApart} h apart · {label(c.status)}</span>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
