import { useState, type ChangeEvent, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Loader2 } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { toApiError } from '../api/client';
import { ErrorBox } from '../components/UI';
import { AuthShell } from './Login';

export default function Register() {
  const { register } = useAuth();
  const nav = useNavigate();
  const [f, setF] = useState({ fullName: '', email: '', phone: '', password: '', confirm: '' });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k: keyof typeof f) => (e: ChangeEvent<HTMLInputElement>) => setF({ ...f, [k]: e.target.value });

  const validate = () => {
    const e: Record<string, string> = {};
    if (f.fullName.trim().length < 2) e.fullName = 'Enter your full name';
    if (!/^\S+@\S+\.\S+$/.test(f.email)) e.email = 'Enter a valid email';
    if (f.phone && !/^[0-9+\- ]{7,20}$/.test(f.phone)) e.phone = 'Phone number is invalid';
    if (f.password.length < 8 || !/[A-Za-z]/.test(f.password) || !/\d/.test(f.password)) e.password = 'At least 8 characters with a letter and a number';
    if (f.password !== f.confirm) e.confirm = 'Passwords do not match';
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const submit = async (ev: FormEvent) => {
    ev.preventDefault();
    setError('');
    if (!validate()) return;
    setBusy(true);
    try {
      await register({ fullName: f.fullName.trim(), email: f.email.trim(), password: f.password, phone: f.phone.trim() || undefined });
      nav('/dashboard', { replace: true });
    } catch (err) {
      const a = toApiError(err);
      setError(a.message);
      if (a.fieldErrors) setErrors(a.fieldErrors);
    } finally { setBusy(false); }
  };

  const field = (k: keyof typeof f, lbl: string, type = 'text', ac?: string) => (
    <div><label className="label" htmlFor={k}>{lbl}</label>
      <input id={k} type={type} className="input" value={f[k]} onChange={set(k)} autoComplete={ac} />
      {errors[k] && <p className="field-error">{errors[k]}</p>}</div>
  );

  return (
    <AuthShell title="Create your account" subtitle="Start reporting civic issues in your area">
      <form onSubmit={submit} className="space-y-4" noValidate>
        {error && <ErrorBox message={error} />}
        {field('fullName', 'Full name', 'text', 'name')}
        {field('email', 'Email', 'email', 'email')}
        {field('phone', 'Phone (optional)', 'tel', 'tel')}
        {field('password', 'Password', 'password', 'new-password')}
        {field('confirm', 'Confirm password', 'password', 'new-password')}
        <button className="btn-primary w-full py-2.5" disabled={busy}>{busy && <Loader2 className="h-4 w-4 animate-spin" />}Create account</button>
      </form>
      <p className="mt-5 text-center text-sm text-slate-600">Already registered? <Link to="/login" className="font-semibold text-brand-600">Log in</Link></p>
    </AuthShell>
  );
}
