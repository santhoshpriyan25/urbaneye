import { useEffect, useState, type ReactElement } from 'react';
import { Area, AreaChart, Bar, BarChart, CartesianGrid, Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { adminApi } from '../api/services';
import { toApiError } from '../api/client';
import type { AdminDashboard } from '../types';
import { ErrorBox, PageHeader, Spinner } from '../components/UI';
import { PRIORITY_COLORS, STATUS_COLORS, label } from '../components/Badges';

const toArr = (o: Record<string, number>) => Object.entries(o).map(([name, value]) => ({ name, value }));

export default function Analytics() {
  const [d, setD] = useState<AdminDashboard | null>(null);
  const [error, setError] = useState('');
  useEffect(() => { adminApi.dashboard().then(setD).catch((e) => setError(toApiError(e).message)); }, []);
  if (error) return <ErrorBox message={error} />;
  if (!d) return <Spinner />;

  const status = toArr(d.byStatus).filter((s) => s.value > 0);
  const resolutionRate = d.total ? Math.round((d.resolved / d.total) * 100) : 0;

  return (
    <div>
      <PageHeader title="Analytics" subtitle={`Resolution rate ${resolutionRate}% · average ${d.avgResolutionHours} hours to resolve`} />
      <div className="grid gap-6 lg:grid-cols-2">
        <Chart title="Reported vs resolved (last 14 days)" wide>
          <AreaChart data={d.last14Days.map((t) => ({ ...t, date: t.date.slice(5) }))}>
            <CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="date" /><YAxis allowDecimals={false} /><Tooltip /><Legend />
            <Area type="monotone" dataKey="reported" name="Reported" stroke="#2563eb" fill="#dbeafe" />
            <Area type="monotone" dataKey="resolved" name="Resolved" stroke="#0d9488" fill="#ccfbf1" />
          </AreaChart>
        </Chart>
        <Chart title="Status distribution">
          <PieChart>
            <Pie data={status} dataKey="value" nameKey="name" innerRadius={60} outerRadius={100} label={(e: any) => label(String(e.name))}>
              {status.map((s) => <Cell key={s.name} fill={STATUS_COLORS[s.name]} />)}
            </Pie><Tooltip formatter={(v, n) => [v, label(String(n))]} />
          </PieChart>
        </Chart>
        <Chart title="Open complaints by priority">
          <BarChart data={toArr(d.byPriority)}>
            <CartesianGrid strokeDasharray="3 3" vertical={false} /><XAxis dataKey="name" /><YAxis allowDecimals={false} /><Tooltip />
            <Bar dataKey="value" name="Open complaints" radius={[6, 6, 0, 0]}>{toArr(d.byPriority).map((p) => <Cell key={p.name} fill={PRIORITY_COLORS[p.name]} />)}</Bar>
          </BarChart>
        </Chart>
        <Chart title="Complaints by category">
          <BarChart data={toArr(d.byCategory)}>
            <CartesianGrid strokeDasharray="3 3" vertical={false} /><XAxis dataKey="name" tick={{ fontSize: 11 }} /><YAxis allowDecimals={false} /><Tooltip />
            <Bar dataKey="value" name="Complaints" fill="#2563eb" radius={[6, 6, 0, 0]} />
          </BarChart>
        </Chart>
        <Chart title="Workload by department">
          <BarChart data={toArr(d.byDepartment)} layout="vertical" margin={{ left: 40 }}>
            <CartesianGrid strokeDasharray="3 3" horizontal={false} /><XAxis type="number" allowDecimals={false} /><YAxis type="category" dataKey="name" width={140} tick={{ fontSize: 11 }} /><Tooltip />
            <Bar dataKey="value" name="Complaints" fill="#0d9488" radius={[0, 6, 6, 0]} />
          </BarChart>
        </Chart>
      </div>
    </div>
  );
}

function Chart({ title, children, wide }: { title: string; children: ReactElement; wide?: boolean }) {
  return (
    <div className={`card p-5 ${wide ? 'lg:col-span-2' : ''}`}>
      <h2 className="mb-4 font-semibold text-slate-900">{title}</h2>
      <div className="h-72"><ResponsiveContainer>{children}</ResponsiveContainer></div>
    </div>
  );
}
