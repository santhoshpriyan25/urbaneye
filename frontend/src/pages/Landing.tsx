import { Link } from 'react-router-dom';
import { Camera, CheckCircle2, MapPin, ShieldCheck, Siren, TrendingUp, Construction, Trash2, Droplets, Waves, Lightbulb } from 'lucide-react';
import { Logo } from '../components/Layout';
import { useAuth } from '../context/AuthContext';

export default function Landing() {
  const { user } = useAuth();
  const home = user ? (user.role === 'ADMIN' ? '/admin' : '/dashboard') : null;
  const features = [
    { icon: <Camera className="h-6 w-6" />, title: 'Report with photos', text: 'Describe the problem and attach up to 5 photos as evidence.' },
    { icon: <MapPin className="h-6 w-6" />, title: 'Pin the exact location', text: 'Choose the spot on an interactive OpenStreetMap map.' },
    { icon: <Siren className="h-6 w-6" />, title: 'Smart priority', text: 'Transparent rules weigh severity, public impact and age.' },
    { icon: <TrendingUp className="h-6 w-6" />, title: 'Track every step', text: 'See each status change from submission to resolution.' },
    { icon: <CheckCircle2 className="h-6 w-6" />, title: 'No proof, no closure', text: 'Fixes need a photo and citizen confirmation, or they count as unverified.' },
    { icon: <ShieldCheck className="h-6 w-6" />, title: 'Public scorecards', text: 'Deadlines, overdue alerts and graded departments that everyone can see.' },
  ];
  const cats = [
    { icon: <Construction />, name: 'Road Damage' }, { icon: <Trash2 />, name: 'Garbage' }, { icon: <Droplets />, name: 'Water Leakage' },
    { icon: <Waves />, name: 'Drainage' }, { icon: <Lightbulb />, name: 'Streetlight' },
  ];
  return (
    <div className="min-h-screen bg-white">
      <header className="mx-auto flex max-w-7xl items-center justify-between px-6 py-5">
        <Logo />
        <div className="flex gap-2">
          {home ? <Link to={home} className="btn-primary">Go to dashboard</Link> : (<>
            <Link to="/transparency" className="btn-outline hidden sm:inline-flex">Transparency</Link>
            <Link to="/login" className="btn-outline">Log in</Link>
            <Link to="/register" className="btn-primary">Get started</Link>
          </>)}
        </div>
      </header>

      <section className="mx-auto grid max-w-7xl items-center gap-12 px-6 py-12 lg:grid-cols-2 lg:py-20">
        <div>
          <span className="rounded-full bg-teal-50 px-3 py-1 text-xs font-semibold text-teal-700">Smart civic issue platform</span>
          <h1 className="mt-5 text-4xl font-bold leading-tight text-slate-900 sm:text-5xl">
            Report it. Track it. <span className="bg-gradient-to-r from-brand-600 to-teal-500 bg-clip-text text-transparent">See it fixed.</span>
          </h1>
          <p className="mt-5 max-w-xl text-lg text-slate-600">
            UrbanEye connects citizens with the departments responsible for potholes, garbage, leaks, drains and streetlights, with full transparency from report to resolution.
          </p>
          <div className="mt-8 flex flex-wrap gap-3">
            <Link to={home ?? '/register'} className="btn-primary px-6 py-3 text-base">Report an issue</Link>
            <Link to="/transparency" className="btn-outline px-6 py-3 text-base">See city performance</Link>
          </div>
        </div>
        <div className="card bg-gradient-to-br from-brand-50 to-teal-50 p-8">
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3">
            {cats.map((c) => (
              <div key={c.name} className="flex flex-col items-center gap-2 rounded-xl bg-white p-4 text-center text-sm font-medium text-slate-700 shadow-sm">
                <span className="text-brand-600">{c.icon}</span>{c.name}
              </div>
            ))}
            <div className="flex flex-col items-center justify-center rounded-xl bg-brand-600 p-4 text-center text-sm font-semibold text-white shadow-sm">+ Other issues</div>
          </div>
          <div className="mt-6 flex items-center justify-between rounded-xl bg-white p-4 shadow-sm">
            {['Submitted', 'Review', 'Assigned', 'In progress', 'Resolved'].map((s, i) => (
              <div key={s} className="flex flex-col items-center gap-1 text-[10px] font-medium text-slate-500 sm:text-xs">
                <span className={`h-3 w-3 rounded-full ${i < 4 ? 'bg-brand-500' : 'bg-teal-500'}`} />{s}
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="bg-slate-50 py-16">
        <div className="mx-auto max-w-7xl px-6">
          <h2 className="text-center text-3xl font-bold text-slate-900">How UrbanEye works</h2>
          <div className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {features.map((f) => (
              <div key={f.title} className="card p-6">
                <span className="inline-flex rounded-lg bg-brand-50 p-2.5 text-brand-600">{f.icon}</span>
                <h3 className="mt-4 font-semibold text-slate-900">{f.title}</h3>
                <p className="mt-1 text-sm text-slate-600">{f.text}</p>
              </div>
            ))}
          </div>
        </div>
      </section>
      <footer className="py-8 text-center text-sm text-slate-500">© {new Date().getFullYear()} UrbanEye · Built with Spring Boot, React & PostgreSQL</footer>
    </div>
  );
}
