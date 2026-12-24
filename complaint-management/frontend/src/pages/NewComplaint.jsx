import { useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errMsg } from '../api.js';

const CHANNELS = ['WEB', 'CALL', 'EMAIL', 'SMS', 'APP'];
const MAX_MB = 5;
const ALLOWED = ['png', 'jpg', 'jpeg', 'pdf', 'txt', 'doc', 'docx'];

export default function NewComplaint() {
  const [form, setForm] = useState({ title: '', description: '', channel: 'WEB' });
  const [error, setError] = useState('');
  const [created, setCreated] = useState(null);
  const [file, setFile] = useState(null);
  const fileInput = useRef(null);

  const pickFile = (e) => {
    const f = e.target.files[0];
    if (!f) { setFile(null); return; }
    const ext = f.name.split('.').pop().toLowerCase();
    if (!ALLOWED.includes(ext)) {
      setError(`File type not allowed. Use: ${ALLOWED.join(', ')}`);
      e.target.value = '';
      setFile(null);
    } else if (f.size > MAX_MB * 1024 * 1024) {
      setError(`File is too large. Maximum size is ${MAX_MB} MB.`);
      e.target.value = '';
      setFile(null);
    } else {
      setError('');
      setFile(f);
    }
  };

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      // details go as JSON, the optional file goes next to it in the same request
      const body = new FormData();
      body.append('data', new Blob([JSON.stringify(form)], { type: 'application/json' }));
      if (file) body.append('file', file);
      const { data } = await api.post('/complaints', body);
      setCreated(data);
      setForm({ title: '', description: '', channel: 'WEB' });
      setFile(null);
      if (fileInput.current) fileInput.current.value = '';
    } catch (err) {
      setError(errMsg(err));
    }
  };

  return (
    <div className="narrow">
      <h1>Register a complaint</h1>

      {created && (
        <div className="notice">
          <strong>Complaint registered: {created.ticketNo}</strong>
          <p>
            Category: {created.category} · Priority: {created.priority} ·
            Assigned to: {created.agentName || 'waiting for an agent'}
          </p>
          {created.attachmentName && <p>Attached file: {created.attachmentName}</p>}
          {created.duplicateOf && (
            <p>This looks similar to your open complaint {created.duplicateOf}. An agent will review both.</p>
          )}
          <Link to="/">View my complaints</Link>
        </div>
      )}

      <form onSubmit={submit}>
        <label>Title
          <input required maxLength={200} value={form.title}
                 onChange={(e) => setForm({ ...form, title: e.target.value })} />
        </label>
        <label>Describe the problem
          <textarea required rows={6} minLength={10} maxLength={2000} value={form.description}
                    onChange={(e) => setForm({ ...form, description: e.target.value })} />
        </label>
        <label>Attach a file about the problem (optional)
          <input ref={fileInput} type="file" accept=".png,.jpg,.jpeg,.pdf,.txt,.doc,.docx" onChange={pickFile} />
          <small className="muted">Screenshot, bill or document. PNG, JPG, PDF, TXT, DOC or DOCX, up to {MAX_MB} MB.</small>
        </label>
        <label>How are you contacting us?
          <select value={form.channel} onChange={(e) => setForm({ ...form, channel: e.target.value })}>
            {CHANNELS.map((c) => <option key={c}>{c}</option>)}
          </select>
        </label>
        {error && <p className="error">{error}</p>}
        <button className="btn" type="submit">Submit complaint</button>
      </form>
    </div>
  );
}