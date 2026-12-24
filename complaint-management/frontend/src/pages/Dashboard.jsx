import { useEffect, useState } from 'react';
import api, { errMsg } from '../api.js';

function Bars({ title, data }) {
  const max = Math.max(1, ...Object.values(data));
  return (
    <section className="panel">
      <h2>{title}</h2>
      {Object.entries(data).map(([k, v]) => (
        <div className="bar-row" key={k}>
          <span className="bar-label">{k.replaceAll('_', ' ').toLowerCase()}</span>
          <div className="bar-track"><div className="bar-fill" style={{ width: `${(v / max) * 100}%` }} /></div>
          <span className="bar-value">{v}</span>
        </div>
      ))}
    </section>
  );
}

export default function Dashboard() {
  const [stats, setStats] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    api.get('/dashboard/stats').then((r) => setStats(r.data)).catch((e) => setError(errMsg(e)));
  }, []);

  if (error) return <p className="error">{error}</p>;
  if (!stats) return <p className="muted">Loading dashboard…</p>;

  return (
    <>
      <h1>Dashboard</h1>
      <div className="cards">
        <div className="card"><span>Total complaints</span><strong>{stats.total}</strong></div>
        <div className="card"><span>SLA breached</span><strong>{stats.escalated}</strong></div>
        <div className="card"><span>Flagged duplicates</span><strong>{stats.duplicates}</strong></div>
      </div>
      <div className="grid-2">
        <Bars title="By status" data={stats.byStatus} />
        <Bars title="By category" data={stats.byCategory} />
      </div>
    </>
  );
}
