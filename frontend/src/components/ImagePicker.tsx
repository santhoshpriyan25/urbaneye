import { useEffect, useState } from 'react';
import { ImagePlus, X } from 'lucide-react';

const MAX = 5 * 1024 * 1024;
const TYPES = ['image/jpeg', 'image/png', 'image/webp'];

export default function ImagePicker({ files, onChange, max = 5 }: { files: File[]; onChange: (f: File[]) => void; max?: number }) {
  const [error, setError] = useState('');
  const [previews, setPreviews] = useState<string[]>([]);

  useEffect(() => {
    const urls = files.map((f) => URL.createObjectURL(f));
    setPreviews(urls);
    return () => urls.forEach(URL.revokeObjectURL);
  }, [files]);

  const add = (list: FileList | null) => {
    if (!list) return;
    setError('');
    const next = [...files];
    for (const f of Array.from(list)) {
      if (!TYPES.includes(f.type)) { setError(`${f.name}: only JPG, PNG or WEBP allowed`); continue; }
      if (f.size > MAX) { setError(`${f.name}: must be 5 MB or smaller`); continue; }
      if (next.length >= max) { setError(`Maximum ${max} photos`); break; }
      next.push(f);
    }
    onChange(next);
  };

  return (
    <div>
      <div className="flex flex-wrap gap-3">
        {previews.map((src, i) => (
          <div key={src} className="relative h-24 w-24 overflow-hidden rounded-lg border border-slate-200">
            <img src={src} alt="" className="h-full w-full object-cover" />
            <button type="button" onClick={() => onChange(files.filter((_, j) => j !== i))}
              className="absolute right-1 top-1 rounded-full bg-white/90 p-0.5 shadow" aria-label="Remove"><X className="h-3.5 w-3.5" /></button>
          </div>
        ))}
        {files.length < max && (
          <label className="flex h-24 w-24 cursor-pointer flex-col items-center justify-center gap-1 rounded-lg border-2 border-dashed border-slate-300 text-xs text-slate-500 hover:border-brand-500 hover:text-brand-600">
            <ImagePlus className="h-6 w-6" />Add photo
            <input type="file" accept="image/jpeg,image/png,image/webp" multiple className="hidden" onChange={(e) => { add(e.target.files); e.target.value = ''; }} />
          </label>
        )}
      </div>
      {error && <p className="field-error">{error}</p>}
      <p className="mt-1 text-xs text-slate-500">Up to {max} photos · JPG, PNG, WEBP · max 5 MB each</p>
    </div>
  );
}
