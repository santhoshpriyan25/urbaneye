import { useState, type ReactNode } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { BarChart3, ClipboardList, FilePlus2, LayoutDashboard, LogOut, Menu, ShieldCheck, X, Activity, Trophy, Globe } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

type Item = { to: string; label: string; icon: ReactNode };

export function Logo({ light = false }: { light?: boolean }) {
  return (
    <div className="flex items-center gap-2">
      <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-gradient-to-br from-brand-600 to-teal-500 text-white"><Activity className="h-5 w-5" /></span>
      <span className={`text-lg font-bold ${light ? 'text-white' : 'text-slate-900'}`}>Urban<span className="text-teal-600">Eye</span></span>
    </div>
  );
}

export default function Layout() {
  const { user, logout } = useAuth();
  const nav = useNavigate();
  const [open, setOpen] = useState(false);
  const isAdmin = user?.role === 'ADMIN';

  const items: Item[] = isAdmin
    ? [
        { to: '/admin', label: 'Dashboard', icon: <LayoutDashboard className="h-5 w-5" /> },
        { to: '/admin/complaints', label: 'Manage Complaints', icon: <ClipboardList className="h-5 w-5" /> },
        { to: '/admin/analytics', label: 'Analytics', icon: <BarChart3 className="h-5 w-5" /> },
        { to: '/admin/departments', label: 'Department Scorecard', icon: <Trophy className="h-5 w-5" /> },
        { to: '/transparency', label: 'Public Transparency', icon: <Globe className="h-5 w-5" /> },
      ]
    : [
        { to: '/dashboard', label: 'Dashboard', icon: <LayoutDashboard className="h-5 w-5" /> },
        { to: '/report', label: 'Report Issue', icon: <FilePlus2 className="h-5 w-5" /> },
        { to: '/complaints', label: 'My Complaints', icon: <ClipboardList className="h-5 w-5" /> },
        { to: '/transparency', label: 'Public Transparency', icon: <Globe className="h-5 w-5" /> },
      ];

  const sidebar = (
    <aside className="flex h-full w-64 flex-col border-r border-slate-200 bg-white">
      <div className="flex h-16 items-center justify-between border-b border-slate-100 px-5">
        <Logo />
        <button className="lg:hidden" onClick={() => setOpen(false)} aria-label="Close menu"><X className="h-5 w-5" /></button>
      </div>
      <nav className="flex-1 space-y-1 p-3">
        {items.map((i) => (
          <NavLink key={i.to} to={i.to} end={i.to === '/admin' || i.to === '/dashboard'} onClick={() => setOpen(false)}
            className={({ isActive }) => `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition ${isActive ? 'bg-brand-50 text-brand-700' : 'text-slate-600 hover:bg-slate-50'}`}>
            {i.icon}{i.label}
          </NavLink>
        ))}
      </nav>
      <div className="border-t border-slate-100 p-4">
        <div className="mb-3 flex items-center gap-3">
          <div className="flex h-9 w-9 items-center justify-center rounded-full bg-teal-100 font-semibold text-teal-700">{user?.fullName.charAt(0).toUpperCase()}</div>
          <div className="min-w-0">
            <p className="truncate text-sm font-semibold text-slate-800">{user?.fullName}</p>
            <p className="flex items-center gap-1 text-xs text-slate-500">{isAdmin && <ShieldCheck className="h-3 w-3" />}{isAdmin ? 'Administrator' : 'Citizen'}</p>
          </div>
        </div>
        <button className="btn-outline w-full" onClick={() => { logout(); nav('/login'); }}><LogOut className="h-4 w-4" />Log out</button>
      </div>
    </aside>
  );

  return (
    <div className="flex min-h-screen">
      <div className="sticky top-0 hidden h-screen lg:block">{sidebar}</div>
      {open && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div className="h-full">{sidebar}</div>
          <div className="flex-1 bg-slate-900/40" onClick={() => setOpen(false)} />
        </div>
      )}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-40 flex h-16 items-center gap-3 border-b border-slate-200 bg-white/90 px-4 backdrop-blur lg:hidden">
          <button onClick={() => setOpen(true)} aria-label="Open menu"><Menu className="h-6 w-6" /></button>
          <Logo />
        </header>
        <main className="mx-auto w-full max-w-7xl flex-1 p-4 sm:p-6 lg:p-8"><Outlet /></main>
      </div>
    </div>
  );
}
