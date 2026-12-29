import { useCallback, useEffect, useState } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { AlertTriangle, ArrowLeft, CheckCircle2, Clock, Copy, Loader2, MapPin, RotateCcw, Star, Building2, Gauge, ThumbsUp } from 'lucide-react';
import { adminApi, complaintApi, metaApi } from '../api/services';
import { fileUrl, toApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import type { ComplaintDetail, Department, DuplicateCandidate, Priority, Status } from '../types';
import { PRIORITIES } from '../types';
import { ErrorBox, Spinner, fmtDate } from '../components/UI';
import { AutoClosedBadge, PriorityBadge, SlaBadge, StatusBadge, label } from '../components/Badges';
import { SingleLocation } from '../components/MapViews';
import Timeline from '../components/Timeline';
import ImagePicker from '../components/ImagePicker';

export default function ComplaintDetails() {
  const { id } = useParams();
  const [params] = useSearchParams();
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';
  const cid = Number(id);
  const [c, setC] = useState<ComplaintDetail | null>(null);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState(params.get('created') ? 'Complaint submitted successfully.' : params.get('supported') ? 'Thanks! You now support this complaint, which raises its priority.' : '');
  const [supBusy, setSupBusy] = useState(false);

  const load = useCallback(() => {
    (isAdmin ? adminApi.get(cid) : complaintApi.get(cid)).then(setC).catch((e) => setError(toApiError(e).message));
  }, [cid, isAdmin]);
  useEffect(load, [load]);

  if (error && !c) return <ErrorBox message={error} />;
  if (!c) return <Spinner />;

  const issueImgs = c.images.filter((i) => i.imageType === 'ISSUE');
  const resImgs = c.images.filter((i) => i.imageType === 'RESOLUTION');
  const onUpdate = (d: ComplaintDetail, msg: string) => { setC(d); setNotice(msg); setError(''); };
  const isSupporter = !isAdmin && c.reporterId !== user?.id;
  const toggleSupport = async () => {
    setSupBusy(true);
    try {
      if (c.supportedByMe) onUpdate(await complaintApi.unsupport(c.id), 'You no longer support this complaint.');
      else onUpdate(await complaintApi.support(c.id), 'Thanks! You now support this complaint.');
    } catch (e) { setError(toApiError(e).message); } finally { setSupBusy(false); }
  };

  return (
    <div>
      <Link to={isAdmin ? '/admin/complaints' : '/complaints'} className="mb-4 inline-flex items-center gap-1 text-sm text-slate-600 hover:text-brand-600"><ArrowLeft className="h-4 w-4" />Back</Link>
      {notice && <div className="mb-4 flex items-center gap-2 rounded-lg border border-teal-200 bg-teal-50 p-3 text-sm text-teal-800"><CheckCircle2 className="h-4 w-4" />{notice}</div>}
      {error && <div className="mb-4"><ErrorBox message={error} /></div>}

      <div className="card p-6">
        <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
          <div>
            <p className="text-sm font-medium text-slate-500">{c.complaintCode} · {c.categoryName}</p>
            <h1 className="mt-1 text-2xl font-bold text-slate-900">{c.title}</h1>
            <p className="mt-1 text-sm text-slate-500">Reported by {c.reporterName}{c.reporterEmail ? ` (${c.reporterEmail})` : ''} · {fmtDate(c.createdAt)}</p>
          </div>
          <div className="flex flex-wrap gap-2"><StatusBadge status={c.status} /><PriorityBadge priority={c.priority} />
            {c.autoClosed ? <AutoClosedBadge /> : <SlaBadge dueAt={c.dueAt} overdue={c.overdue} status={c.status} slaBreached={c.slaBreached} />}</div>
        </div>
        {c.duplicateOfCode && <p className="mt-3 rounded-md bg-amber-50 p-2 text-sm text-amber-800">Marked as a duplicate of {c.duplicateOfCode}</p>}
        <div className="mt-4 flex flex-wrap items-center gap-3 text-sm">
          <span className="inline-flex items-center gap-1.5 rounded-lg bg-brand-50 px-3 py-1.5 font-medium text-brand-700"><ThumbsUp className="h-4 w-4" />{c.supportCount} citizen(s) also affected</span>
          {isSupporter && c.status !== 'RESOLVED' && (
            <button className={c.supportedByMe ? 'btn-outline py-1.5' : 'btn-teal py-1.5'} onClick={toggleSupport} disabled={supBusy}>
              {supBusy ? <Loader2 className="h-4 w-4 animate-spin" /> : <ThumbsUp className="h-4 w-4" />}{c.supportedByMe ? 'Remove my support' : 'Me too'}
            </button>
          )}
        </div>
        {c.overdue && (
          <p className="mt-3 flex items-center gap-2 rounded-md bg-red-50 p-2 text-sm text-red-700"><AlertTriangle className="h-4 w-4" />
            This complaint missed its {c.slaHours} h resolution target (due {fmtDate(c.dueAt)}). Its priority has been escalated.</p>
        )}
        {c.autoClosed && (
          <p className="mt-3 flex items-center gap-2 rounded-md bg-amber-50 p-2 text-sm text-amber-800"><AlertTriangle className="h-4 w-4" />
            Auto-closed as <b>unverified</b>: the citizen did not confirm in time, so this is not counted as a verified fix.{!isAdmin && !isSupporter ? ' You can still confirm or reopen below.' : ''}</p>
        )}
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          <div className="card p-6">
            <h2 className="font-semibold text-slate-900">Description</h2>
            <p className="mt-2 whitespace-pre-line text-slate-700">{c.description}</p>
            <dl className="mt-5 grid gap-4 text-sm sm:grid-cols-2 lg:grid-cols-4">
              <div><dt className="flex items-center gap-1 text-slate-500"><Building2 className="h-4 w-4" />Department</dt><dd className="font-medium">{c.departmentName ?? 'Not assigned yet'}</dd></div>
              <div><dt className="flex items-center gap-1 text-slate-500"><Gauge className="h-4 w-4" />Priority score</dt><dd className="font-medium">{c.priorityScore} · impact {label(c.impactLevel)}</dd></div>
              <div><dt className="flex items-center gap-1 text-slate-500"><Clock className="h-4 w-4" />Resolution target</dt><dd className="font-medium">{c.slaHours} h · due {fmtDate(c.dueAt)}</dd></div>
              <div><dt className="text-slate-500">Resolved at</dt><dd className="font-medium">{fmtDate(c.resolvedAt)}</dd></div>
            </dl>
            {c.priorityReason && <p className="mt-3 rounded-md bg-slate-50 p-2 font-mono text-xs text-slate-600">Priority rule: {c.priorityReason}</p>}
          </div>

          <Gallery title="Issue photos" imgs={issueImgs.map((i) => i.url)} empty="No photos were attached." />
          {(resImgs.length > 0 || c.status === 'RESOLVED') && <Gallery title="Resolution evidence" imgs={resImgs.map((i) => i.url)} empty="No resolution photo uploaded." />}

          {!isAdmin && !isSupporter && c.status === 'RESOLVED' && c.citizenVerified === null && (
            <VerifyPanel id={c.id} onDone={onUpdate} onError={setError} />
          )}
          {!isAdmin && !isSupporter && c.citizenVerified === true && <div className="card p-5 text-sm text-teal-800"><CheckCircle2 className="mr-1 inline h-4 w-4" />You confirmed this issue is resolved. Thank you!</div>}

          {c.feedback.length > 0 && (
            <div className="card p-6">
              <h2 className="mb-3 font-semibold text-slate-900">Citizen feedback</h2>
              <ul className="space-y-3">
                {c.feedback.map((f) => (
                  <li key={f.id} className="rounded-lg border border-slate-100 p-3 text-sm">
                    <span className={`font-semibold ${f.confirmed ? 'text-teal-700' : 'text-rose-700'}`}>{f.confirmed ? 'Confirmed resolved' : 'Reopened'}</span>
                    {f.rating && <span className="ml-2 text-amber-500">{'★'.repeat(f.rating)}{'☆'.repeat(5 - f.rating)}</span>}
                    {f.comment && <p className="mt-1 text-slate-700">{f.comment}</p>}
                    <p className="mt-1 text-xs text-slate-500">{f.user} · {fmtDate(f.createdAt)}</p>
                  </li>
                ))}
              </ul>
            </div>
          )}
        </div>

        <div className="space-y-6">
          {isAdmin && <AdminPanel c={c} onDone={onUpdate} onError={setError} />}
          <div className="card p-4">
            <h2 className="mb-3 flex items-center gap-1 font-semibold text-slate-900"><MapPin className="h-4 w-4" />Location</h2>
            <div className="h-56"><SingleLocation lat={c.latitude} lng={c.longitude} /></div>
            <p className="mt-2 text-xs text-slate-500">{c.address ?? ''} ({c.latitude.toFixed(5)}, {c.longitude.toFixed(5)})</p>
          </div>
          <div className="card p-6">
            <h2 className="mb-4 font-semibold text-slate-900">History</h2>
            <Timeline items={c.history} />
          </div>
        </div>
      </div>
    </div>
  );
}

function Gallery({ title, imgs, empty }: { title: string; imgs: string[]; empty: string }) {
  return (
    <div className="card p-6">
      <h2 className="mb-3 font-semibold text-slate-900">{title}</h2>
      {imgs.length === 0 ? <p className="text-sm text-slate-500">{empty}</p> : (
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
          {imgs.map((u) => <a key={u} href={fileUrl(u)} target="_blank" rel="noreferrer"><img src={fileUrl(u)} alt="" className="h-36 w-full rounded-lg object-cover" /></a>)}
        </div>
      )}
    </div>
  );
}

function VerifyPanel({ id, onDone, onError }: { id: number; onDone: (d: ComplaintDetail, m: string) => void; onError: (m: string) => void }) {
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [mode, setMode] = useState<'confirm' | 'reopen'>('confirm');
  const [busy, setBusy] = useState(false);

  const go = async () => {
    if (mode === 'reopen' && comment.trim().length < 3) { onError('Please describe what is still wrong.'); return; }
    setBusy(true);
    try {
      if (mode === 'confirm') onDone(await complaintApi.confirm(id, rating, comment.trim() || undefined), 'Thanks for confirming the resolution!');
      else onDone(await complaintApi.reopen(id, comment.trim()), 'Complaint reopened. The administrators have been notified in the dashboard.');
    } catch (e) { onError(toApiError(e).message); } finally { setBusy(false); }
  };

  return (
    <div className="card border-teal-200 p-6">
      <h2 className="font-semibold text-slate-900">Was the problem actually fixed?</h2>
      <p className="mt-1 text-sm text-slate-500">Check the resolution evidence above and let us know.</p>
      <div className="mt-4 flex gap-2">
        <button className={mode === 'confirm' ? 'btn-teal' : 'btn-outline'} onClick={() => setMode('confirm')}><CheckCircle2 className="h-4 w-4" />Yes, it's fixed</button>
        <button className={mode === 'reopen' ? 'btn-danger' : 'btn-outline'} onClick={() => setMode('reopen')}><RotateCcw className="h-4 w-4" />No, reopen</button>
      </div>
      {mode === 'confirm' && (
        <div className="mt-4 flex items-center gap-1">
          {[1, 2, 3, 4, 5].map((n) => (
            <button key={n} type="button" onClick={() => setRating(n)} aria-label={`${n} stars`}>
              <Star className={`h-6 w-6 ${n <= rating ? 'fill-amber-400 text-amber-400' : 'text-slate-300'}`} />
            </button>
          ))}
        </div>
      )}
      <textarea className="input mt-4" rows={3} maxLength={500} placeholder={mode === 'confirm' ? 'Optional comment' : 'What is still wrong? (required)'} value={comment} onChange={(e) => setComment(e.target.value)} />
      <button className={`${mode === 'confirm' ? 'btn-teal' : 'btn-danger'} mt-3`} onClick={go} disabled={busy}>{busy && <Loader2 className="h-4 w-4 animate-spin" />}Submit</button>
    </div>
  );
}

function AdminPanel({ c, onDone, onError }: { c: ComplaintDetail; onDone: (d: ComplaintDetail, m: string) => void; onError: (m: string) => void }) {
  const [depts, setDepts] = useState<Department[]>([]);
  const [dept, setDept] = useState<string>(c.departmentId ? String(c.departmentId) : '');
  const [next, setNext] = useState<Status | ''>('');
  const [remark, setRemark] = useState('');
  const [resRemark, setResRemark] = useState('');
  const [resFiles, setResFiles] = useState<File[]>([]);
  const [prio, setPrio] = useState<Priority>(c.priority);
  const [dups, setDups] = useState<DuplicateCandidate[] | null>(null);
  const [busy, setBusy] = useState('');

  useEffect(() => { metaApi.departments().then(setDepts).catch(() => undefined); }, []);
  useEffect(() => { adminApi.duplicatesOf(c.id).then(setDups).catch(() => setDups([])); }, [c.id]);
  useEffect(() => { setPrio(c.priority); }, [c.priority]);

  const run = async (key: string, fn: () => Promise<ComplaintDetail>, msg: string) => {
    setBusy(key);
    try { onDone(await fn(), msg); setRemark(''); setNext(''); } catch (e) { onError(toApiError(e).message); } finally { setBusy(''); }
  };
  const statusOptions = c.allowedNextStatuses.filter((s) => s !== 'RESOLVED' && s !== 'ASSIGNED');
  const canResolve = c.allowedNextStatuses.includes('RESOLVED');

  return (
    <div className="card space-y-5 p-6">
      <h2 className="font-semibold text-slate-900">Admin actions</h2>

      {c.status !== 'RESOLVED' && (
        <div>
          <label className="label">Assign department</label>
          <div className="flex gap-2">
            <select className="input" value={dept} onChange={(e) => setDept(e.target.value)}>
              <option value="">Select department</option>
              {depts.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
            </select>
            <button className="btn-primary" disabled={!dept || busy === 'assign'} onClick={() => run('assign', () => adminApi.assign(c.id, Number(dept)), 'Department assigned.')}>
              {busy === 'assign' ? <Loader2 className="h-4 w-4 animate-spin" /> : 'Assign'}
            </button>
          </div>
        </div>
      )}

      {statusOptions.length > 0 && (
        <div>
          <label className="label">Change status</label>
          <select className="input" value={next} onChange={(e) => setNext(e.target.value as Status)}>
            <option value="">Select next status</option>
            {statusOptions.map((s) => <option key={s} value={s}>{label(s)}</option>)}
          </select>
          <input className="input mt-2" placeholder="Remark (optional)" maxLength={500} value={remark} onChange={(e) => setRemark(e.target.value)} />
          <button className="btn-primary mt-2 w-full" disabled={!next || busy === 'status'} onClick={() => next && run('status', () => adminApi.status(c.id, next, remark), `Status changed to ${label(next)}.`)}>
            {busy === 'status' && <Loader2 className="h-4 w-4 animate-spin" />}Update status
          </button>
          {c.allowedNextStatuses.includes('ASSIGNED') && <p className="mt-1 text-xs text-slate-500">Assigning a department moves the complaint to Assigned.</p>}
        </div>
      )}

      {canResolve && (
        <div className="rounded-lg border border-teal-200 bg-teal-50/50 p-4">
          <label className="label">Mark as resolved</label>
          <textarea className="input" rows={2} maxLength={500} placeholder="What was done?" value={resRemark} onChange={(e) => setResRemark(e.target.value)} />
          <div className="mt-2"><ImagePicker files={resFiles} onChange={setResFiles} max={3} /></div>
          <p className="mt-2 text-xs text-teal-800">A photo of the fixed issue is required. The citizen then has 7 days to verify.</p>
          <button className="btn-teal mt-3 w-full" disabled={busy === 'resolve' || resFiles.length === 0} onClick={() => run('resolve', () => adminApi.resolve(c.id, resRemark, resFiles), 'Complaint resolved. Waiting for citizen verification.')}>
            {busy === 'resolve' && <Loader2 className="h-4 w-4 animate-spin" />}Resolve with evidence
          </button>
        </div>
      )}

      {c.status === 'RESOLVED' && (
        <p className="rounded-md bg-slate-50 p-3 text-sm text-slate-600">
          Citizen verification: <b>{c.autoClosed ? 'auto-closed (unverified)' : c.citizenVerified === null ? 'pending' : c.citizenVerified ? 'confirmed' : 'reopened'}</b>
        </p>
      )}

      <div>
        <label className="label">Override priority</label>
        <div className="flex gap-2">
          <select className="input" value={prio} onChange={(e) => setPrio(e.target.value as Priority)}>
            {PRIORITIES.map((p) => <option key={p} value={p}>{label(p)}</option>)}
          </select>
          <button className="btn-outline" disabled={prio === c.priority || busy === 'prio'} onClick={() => run('prio', () => adminApi.priority(c.id, prio), 'Priority updated.')}>Save</button>
        </div>
      </div>

      <div>
        <h3 className="mb-2 flex items-center gap-1 text-sm font-semibold text-slate-800"><Copy className="h-4 w-4" />Possible duplicates</h3>
        {dups === null ? <p className="text-xs text-slate-500">Checking…</p> : dups.length === 0 ? <p className="text-xs text-slate-500">None found (same category, within 150 m, ±7 days).</p> : (
          <ul className="space-y-2">
            {dups.map((d) => (
              <li key={d.id} className="rounded-lg border border-amber-200 bg-amber-50 p-2 text-xs">
                <Link to={`/admin/complaints/${d.id}`} className="font-semibold text-brand-700">{d.complaintCode}</Link> · {d.title}
                <p className="text-slate-600">{Math.round(d.distanceMeters)} m away · {d.hoursApart} h apart · {label(d.status)}</p>
                {!c.duplicateOfCode && (
                  <button className="mt-1 font-medium text-amber-800 underline" disabled={busy === 'dup'}
                    onClick={() => run('dup', () => adminApi.markDuplicate(c.id, d.id), `Marked as duplicate of ${d.complaintCode}.`)}>Mark this complaint as its duplicate</button>
                )}
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}
