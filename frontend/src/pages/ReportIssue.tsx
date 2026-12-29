import { useEffect, useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { Crosshair, Loader2, Send, ThumbsUp, Users } from 'lucide-react';
import { complaintApi, metaApi } from '../api/services';
import { toApiError } from '../api/client';
import type { Category, Impact, NearbyComplaint } from '../types';
import { ErrorBox, PageHeader, fmtDate } from '../components/UI';
import { StatusBadge } from '../components/Badges';
import { LocationPicker } from '../components/MapViews';
import ImagePicker from '../components/ImagePicker';

const IMPACTS: { v: Impact; l: string }[] = [
  { v: 'INDIVIDUAL', l: 'Just me / one household' }, { v: 'STREET', l: 'My street' },
  { v: 'NEIGHBOURHOOD', l: 'The whole neighbourhood' }, { v: 'CITY_WIDE', l: 'A major road / city-wide' },
];

export default function ReportIssue() {
  const nav = useNavigate();
  const [cats, setCats] = useState<Category[]>([]);
  const [f, setF] = useState({ title: '', description: '', categoryId: '', impactLevel: 'STREET' as Impact, address: '' });
  const [loc, setLoc] = useState<[number, number] | null>(null);
  const [files, setFiles] = useState<File[]>([]);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const [locating, setLocating] = useState(false);
  const [nearby, setNearby] = useState<NearbyComplaint[]>([]);
  const [supporting, setSupporting] = useState<number | null>(null);

  useEffect(() => { metaApi.categories().then(setCats).catch((e) => setError(toApiError(e).message)); }, []);

  // "Me too": look for open complaints of the same kind near the chosen spot
  useEffect(() => {
    if (!loc || !f.categoryId) { setNearby([]); return; }
    const t = setTimeout(() => {
      complaintApi.nearby(loc[0], loc[1], Number(f.categoryId)).then(setNearby).catch(() => setNearby([]));
    }, 400);
    return () => clearTimeout(t);
  }, [loc, f.categoryId]);

  const supportExisting = async (n: NearbyComplaint) => {
    setSupporting(n.id);
    setError('');
    try {
      await complaintApi.support(n.id);
      nav(`/complaints/${n.id}?supported=1`);
    } catch (err) { setError(toApiError(err).message); } finally { setSupporting(null); }
  };

  const useMyLocation = () => {
    if (!navigator.geolocation) { setError('Geolocation is not supported by this browser'); return; }
    setLocating(true);
    navigator.geolocation.getCurrentPosition(
      (p) => { setLoc([p.coords.latitude, p.coords.longitude]); setLocating(false); },
      () => { setError('Could not get your location. Click on the map instead.'); setLocating(false); },
      { enableHighAccuracy: true, timeout: 10000 },
    );
  };

  const validate = () => {
    const e: Record<string, string> = {};
    if (f.title.trim().length < 5) e.title = 'Title must be at least 5 characters';
    if (f.description.trim().length < 10) e.description = 'Description must be at least 10 characters';
    if (!f.categoryId) e.categoryId = 'Choose a category';
    if (!loc) e.location = 'Pick the location on the map';
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const submit = async (ev: FormEvent) => {
    ev.preventDefault();
    setError('');
    if (!validate() || !loc) return;
    setBusy(true);
    try {
      const c = await complaintApi.create({
        title: f.title.trim(), description: f.description.trim(), categoryId: Number(f.categoryId), impactLevel: f.impactLevel,
        latitude: loc[0], longitude: loc[1], address: f.address.trim() || undefined,
      }, files);
      nav(`/complaints/${c.id}?created=1`);
    } catch (err) {
      const a = toApiError(err);
      setError(a.message);
      if (a.fieldErrors) setErrors(a.fieldErrors);
    } finally { setBusy(false); }
  };

  return (
    <div>
      <PageHeader title="Report an issue" subtitle="Give details, add photos and pin the exact location" />
      <form onSubmit={submit} noValidate className="grid gap-6 lg:grid-cols-2">
        <div className="card space-y-4 p-6">
          {error && <ErrorBox message={error} />}
          <div><label className="label" htmlFor="title">Title</label>
            <input id="title" className="input" maxLength={150} placeholder="e.g. Large pothole near bus stop" value={f.title} onChange={(e) => setF({ ...f, title: e.target.value })} />
            {errors.title && <p className="field-error">{errors.title}</p>}</div>
          <div><label className="label" htmlFor="cat">Category</label>
            <select id="cat" className="input" value={f.categoryId} onChange={(e) => setF({ ...f, categoryId: e.target.value })}>
              <option value="">Select a category</option>
              {cats.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
            {errors.categoryId && <p className="field-error">{errors.categoryId}</p>}</div>
          <div><label className="label" htmlFor="desc">Description</label>
            <textarea id="desc" rows={5} maxLength={2000} className="input" placeholder="What is the problem? Since when? Any danger?" value={f.description} onChange={(e) => setF({ ...f, description: e.target.value })} />
            <div className="flex justify-between">{errors.description ? <p className="field-error">{errors.description}</p> : <span />}<span className="text-xs text-slate-400">{f.description.length}/2000</span></div></div>
          <div><label className="label" htmlFor="impact">Who is affected?</label>
            <select id="impact" className="input" value={f.impactLevel} onChange={(e) => setF({ ...f, impactLevel: e.target.value as Impact })}>
              {IMPACTS.map((i) => <option key={i.v} value={i.v}>{i.l}</option>)}
            </select>
            <p className="mt-1 text-xs text-slate-500">Used with the category's severity to set priority.</p></div>
          <div><span className="label">Photos</span><ImagePicker files={files} onChange={setFiles} /></div>
        </div>

        <div className="card flex flex-col gap-4 p-6">
          <div className="flex items-center justify-between">
            <span className="label mb-0">Location</span>
            <button type="button" className="btn-outline py-1.5" onClick={useMyLocation} disabled={locating}>
              {locating ? <Loader2 className="h-4 w-4 animate-spin" /> : <Crosshair className="h-4 w-4" />}Use my location
            </button>
          </div>
          <div className="h-80 lg:h-96"><LocationPicker value={loc} onChange={(lat, lng) => setLoc([lat, lng])} /></div>
          <p className="text-xs text-slate-500">{loc ? `Selected: ${loc[0].toFixed(6)}, ${loc[1].toFixed(6)} (drag the pin to adjust)` : 'Click on the map to drop a pin.'}</p>
          {errors.location && <p className="field-error">{errors.location}</p>}
          {nearby.length > 0 && (
            <div className="rounded-lg border border-amber-200 bg-amber-50 p-3">
              <p className="flex items-center gap-1.5 text-sm font-semibold text-amber-900"><Users className="h-4 w-4" />Already reported nearby?</p>
              <p className="mt-0.5 text-xs text-amber-800">Supporting an existing complaint raises its priority and avoids duplicates.</p>
              <ul className="mt-2 space-y-2">
                {nearby.map((n) => (
                  <li key={n.id} className="flex flex-wrap items-center justify-between gap-2 rounded-md bg-white p-2 text-sm">
                    <span className="min-w-0">
                      <span className="font-medium text-slate-900">{n.title}</span>
                      <span className="block text-xs text-slate-500">{n.complaintCode} · {Math.round(n.distanceMeters)} m away · {fmtDate(n.createdAt)} · {n.supportCount} supporter(s)</span>
                    </span>
                    <span className="flex items-center gap-2">
                      <StatusBadge status={n.status} />
                      {n.mine ? <span className="text-xs text-slate-500">Your report</span>
                        : n.supportedByMe ? <span className="text-xs font-medium text-teal-700">Supported</span>
                        : <button type="button" className="btn-teal py-1 text-xs" disabled={supporting === n.id} onClick={() => supportExisting(n)}>
                            {supporting === n.id ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <ThumbsUp className="h-3.5 w-3.5" />}Me too
                          </button>}
                    </span>
                  </li>
                ))}
              </ul>
              <p className="mt-2 text-xs text-amber-800">Different problem? Just submit your own complaint below.</p>
            </div>
          )}
          <div><label className="label" htmlFor="addr">Address / landmark (optional)</label>
            <input id="addr" className="input" maxLength={255} placeholder="e.g. Opp. City Bank, MG Road" value={f.address} onChange={(e) => setF({ ...f, address: e.target.value })} /></div>
          <button className="btn-primary mt-auto py-3" disabled={busy}>{busy ? <Loader2 className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}Submit complaint</button>
        </div>
      </form>
    </div>
  );
}
