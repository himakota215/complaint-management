import { useCallback, useEffect, useState } from 'react';
import api, { errMsg } from '../api.js';
import { useAuth } from '../AuthContext.jsx';

// same workflow as the backend Status enum
const NEXT = {
  NEW: ['ASSIGNED', 'IN_PROGRESS'],
  ASSIGNED: ['IN_PROGRESS'],
  IN_PROGRESS: ['PENDING_CUSTOMER', 'RESOLVED'],
  PENDING_CUSTOMER: ['IN_PROGRESS', 'RESOLVED'],
  RESOLVED: ['CLOSED', 'IN_PROGRESS'],
  CLOSED: [],
};
const STATUSES = Object.keys(NEXT);
const label = (s) => s.replaceAll('_', ' ').toLowerCase();
const fmt = (d) => (d ? new Date(d).toLocaleString() : '-');

export default function Complaints() {
  const { user } = useAuth();
  const staff = user.role !== 'CUSTOMER';
  const [rows, setRows] = useState([]);
  const [agents, setAgents] = useState([]);
  const [filter, setFilter] = useState('ALL');
  const [search, setSearch] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      const { data } = await api.get('/complaints');
      setRows(data);
      setError('');
    } catch (err) {
      setError(errMsg(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
    if (user.role === 'ADMIN') api.get('/agents').then((r) => setAgents(r.data)).catch(() => {});
  }, [load, user.role]);

  const changeStatus = async (id, status) => {
    try {
      await api.patch(`/complaints/${id}/status`, { status });
      load();
    } catch (err) {
      setError(errMsg(err));
    }
  };

  // the file needs the login token, so we fetch it with axios and then save it
  const download = async (c) => {
    try {
      const res = await api.get(`/complaints/${c.id}/attachment`, { responseType: 'blob' });
      const url = URL.createObjectURL(res.data);
      const a = document.createElement('a');
      a.href = url;
      a.download = c.attachmentName;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
    } catch {
      setError('Could not download the attachment.');
    }
  };

  const assign = async (id, agentId) => {
    if (!agentId) return;
    try {
      await api.patch(`/complaints/${id}/assign/${agentId}`);
      load();
    } catch (err) {
      setError(errMsg(err));
    }
  };

  const shown = rows.filter(
    (c) =>
      (filter === 'ALL' || c.status === filter) &&
      (c.title + c.ticketNo + c.category).toLowerCase().includes(search.toLowerCase())
  );

  return (
    <>
      <div className="toolbar">
        <h1>{user.role === 'CUSTOMER' ? 'My complaints' : user.role === 'AGENT' ? 'My assigned complaints' : 'All complaints'}</h1>
        <div className="filters">
          <input placeholder="Search ticket, title, category" value={search}
                 onChange={(e) => setSearch(e.target.value)} />
          <select value={filter} onChange={(e) => setFilter(e.target.value)}>
            <option value="ALL">All statuses</option>
            {STATUSES.map((s) => <option key={s} value={s}>{label(s)}</option>)}
          </select>
          <button className="btn ghost" onClick={load}>Refresh</button>
        </div>
      </div>

      {error && <p className="error">{error}</p>}
      {loading && <p className="muted">Loading complaints…</p>}
      {!loading && shown.length === 0 && (
        <p className="empty">
          {user.role === 'CUSTOMER'
            ? 'You have no complaints yet. Use "New complaint" to register one.'
            : 'No complaints match this view.'}
        </p>
      )}

      {shown.length > 0 && (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Ticket</th><th>Complaint</th><th>Channel</th><th>Priority</th>
                <th>Status</th><th>Agent</th><th>SLA due</th>{staff && <th>Actions</th>}
              </tr>
            </thead>
            <tbody>
              {shown.map((c) => (
                <tr key={c.id}>
                  <td className="nowrap">{c.ticketNo}</td>
                  <td>
                    <div className="title">{c.title}</div>
                    <div className="desc">{c.description}</div>
                    {c.attachmentName && (
                      <button type="button" className="link-btn" onClick={() => download(c)}>
                        📎 {c.attachmentName}
                      </button>
                    )}
                    <div className="tags">
                      <span className="tag">{c.category}</span>
                      {staff && <span className="tag plain">by {c.customerName}</span>}
                      {c.duplicateOf && <span className="tag warn">Duplicate of {c.duplicateOf}</span>}
                      {c.escalated && <span className="tag danger">SLA breached</span>}
                    </div>
                  </td>
                  <td>{c.channel}</td>
                  <td><span className={`pill p-${c.priority}`}>{c.priority}</span></td>
                  <td><span className={`pill s-${c.status}`}>{label(c.status)}</span></td>
                  <td>{c.agentName || <span className="muted">Unassigned</span>}</td>
                  <td className="nowrap">{fmt(c.slaDueAt)}</td>
                  {staff && (
                    <td>
                      <select value="" disabled={NEXT[c.status].length === 0}
                              onChange={(e) => changeStatus(c.id, e.target.value)}>
                        <option value="">Change status</option>
                        {NEXT[c.status].map((s) => <option key={s} value={s}>{label(s)}</option>)}
                      </select>
                      {user.role === 'ADMIN' && (
                        <select value="" onChange={(e) => assign(c.id, e.target.value)}>
                          <option value="">Assign to…</option>
                          {agents.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}
                        </select>
                      )}
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}