import { useCallback, useEffect, useState } from 'react';
import { Info, Loader2, PlayCircle, Save, Trophy } from 'lucide-react';
import { Bar, BarChart, CartesianGrid, Cell, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { adminApi, metaApi } from '../api/services';
import { toApiError } from '../api/client';
import type { Category, DepartmentScore } from '../types';
import { ErrorBox, PageHeader, Spinner } from '../components/UI';
import { GradeBadge } from '../components/Badges';

const pct = (v: number | null) => (v == null ? '—' : `${v}%`);
const barColor = (s: number) => (s >= 85 ? '#0d9488' : s >= 70 ? '#2dd4bf' : s >= 55 ? '#f59e0b' : s >= 40 ? '#f97316' : '#dc2626');

export default function DepartmentScorecard() {
  const [rows, setRows] = useState<DepartmentScore[] | null>(null);
  const [cats, setCats] = useState<Category[]>([]);
  const [edits, setEdits] = useState<Record<number, string>>({});
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState<string>('');

  const load = useCallback(() => {
    adminApi.scorecard().then(setRows).catch((e) => setError(toApiError(e).message));
    metaApi.categories().then((c) => { setCats(c); setEdits(Object.fromEntries(c.map((x) => [x.id, String(x.slaHours)]))); }).catch(() => undefined);
  }, []);
  useEffect(load, [load]);

  const saveSla = async (cat: Category) => {
    const hours = Number(edits[cat.id]);
    if (!(hours > 0)) { setError('Enter a positive number of hours'); return; }
    setBusy(`sla-${cat.id}`);
    try {
      await adminApi.updateSla(cat.id, hours);
      setNotice(`${cat.name}: target set to ${hours} h. Open deadlines were recalculated.`);
      setError('');
      load();
    } catch (e) { setError(toApiError(e).message); } finally { setBusy(''); }
  };

  const runCheck = async () => {
    setBusy('run');
    try {
      const r = await adminApi.runMaintenance();
      setNotice(`Accountability check done: ${r.newlyOverdue} newly overdue, ${r.autoClosed} auto-closed as unverified.`);
      load();
    } catch (e) { setError(toApiError(e).message); } finally { setBusy(''); }
  };

  if (error && !rows) return <ErrorBox message={error} />;
  if (!rows) return <Spinner />;
  const ranked = rows.filter((r) => r.score != null);

  return (
    <div>
      <PageHeader title="Department scorecard" subtitle="Who resolves complaints on time, with proof, and to citizens' satisfaction"
        action={<button className="btn-outline" onClick={runCheck} disabled={busy === 'run'}>{busy === 'run' ? <Loader2 className="h-4 w-4 animate-spin" /> : <PlayCircle className="h-4 w-4" />}Run accountability check now</button>} />
      {notice && <div className="mb-4 rounded-lg border border-teal-200 bg-teal-50 p-3 text-sm text-teal-800">{notice}</div>}
      {error && <div className="mb-4"><ErrorBox message={error} /></div>}

      <div className="mb-6 flex items-start gap-2 rounded-lg border border-slate-200 bg-white p-4 text-sm text-slate-600">
        <Info className="mt-0.5 h-4 w-4 shrink-0 text-brand-600" />
        <p><b>Score (0–100)</b> = SLA compliance × 40% + citizen-verified rate × 25% + (100 − reopen rate) × 20% + average rating × 15%.
          Only parts with data are counted. Grades: A ≥ 85, B ≥ 70, C ≥ 55, D ≥ 40, else E.</p>
      </div>

      {ranked.length > 0 && (
        <div className="card mb-6 p-5">
          <h2 className="mb-4 flex items-center gap-2 font-semibold text-slate-900"><Trophy className="h-5 w-5 text-amber-500" />Ranking</h2>
          <div className="h-64">
            <ResponsiveContainer>
              <BarChart data={ranked} layout="vertical" margin={{ left: 40 }}>
                <CartesianGrid strokeDasharray="3 3" horizontal={false} />
                <XAxis type="number" domain={[0, 100]} />
                <YAxis type="category" dataKey="name" width={150} tick={{ fontSize: 12 }} />
                <Tooltip />
                <Bar dataKey="score" name="Score" radius={[0, 6, 6, 0]}>{ranked.map((r) => <Cell key={r.id} fill={barColor(r.score ?? 0)} />)}</Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      )}

      <div className="card overflow-x-auto">
        <table className="min-w-full text-sm">
          <thead className="border-b border-slate-200 text-left text-xs uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-3">Grade</th><th className="px-4 py-3">Department</th><th className="px-4 py-3">Assigned</th>
              <th className="px-4 py-3">Open</th><th className="px-4 py-3">Overdue</th><th className="px-4 py-3">Within SLA</th>
              <th className="px-4 py-3">Verified</th><th className="px-4 py-3">Reopen rate</th><th className="px-4 py-3">Rating</th><th className="px-4 py-3">Avg. time</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {rows.map((r) => (
              <tr key={r.id} className="hover:bg-slate-50">
                <td className="px-4 py-3"><div className="flex items-center gap-2"><GradeBadge grade={r.grade} /><span className="font-semibold">{r.score ?? ''}</span></div></td>
                <td className="px-4 py-3 font-medium text-slate-900">{r.name}</td>
                <td className="px-4 py-3">{r.assigned}</td>
                <td className="px-4 py-3">{r.open}</td>
                <td className={`px-4 py-3 ${r.overdueOpen > 0 ? 'font-semibold text-red-600' : ''}`}>{r.overdueOpen}</td>
                <td className="px-4 py-3">{pct(r.slaCompliance)}</td>
                <td className="px-4 py-3">{pct(r.verifiedRate)}</td>
                <td className="px-4 py-3">{pct(r.reopenRate)}</td>
                <td className="px-4 py-3">{r.avgRating == null ? '—' : `${r.avgRating} ★`}</td>
                <td className="px-4 py-3">{r.avgResolutionHours == null ? '—' : `${r.avgResolutionHours} h`}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="card mt-6 p-5">
        <h2 className="font-semibold text-slate-900">Resolution targets (SLA)</h2>
        <p className="mt-1 text-sm text-slate-500">How many hours each department has to fix a complaint. Missing the target flags it as overdue and raises its priority.
          For a live demo, set a category to 0.05 h (3 minutes).</p>
        <div className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {cats.map((c) => (
            <div key={c.id} className="flex items-center gap-2 rounded-lg border border-slate-200 p-3">
              <span className="flex-1 text-sm font-medium text-slate-800">{c.name}</span>
              <input className="input w-24" type="number" min="0.05" step="0.05" value={edits[c.id] ?? ''} onChange={(e) => setEdits({ ...edits, [c.id]: e.target.value })} />
              <span className="text-xs text-slate-500">h</span>
              <button className="btn-outline px-2 py-1.5" title="Save" disabled={busy === `sla-${c.id}` || String(c.slaHours) === edits[c.id]} onClick={() => saveSla(c)}>
                {busy === `sla-${c.id}` ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
              </button>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
