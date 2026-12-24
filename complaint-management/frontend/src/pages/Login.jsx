import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import api, { errMsg } from '../api.js';
import { useAuth } from '../AuthContext.jsx';

export default function Login() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ email: '', password: '' });
  const [error, setError] = useState('');

  if (user) return <Navigate to="/" replace />;

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const { data } = await api.post('/auth/login', form);
      login(data);
      navigate('/');
    } catch (err) {
      setError(errMsg(err));
    }
  };

  return (
    <div className="auth-card">
      <h1>Log in to Complaint Management</h1>
      <form onSubmit={submit}>
        <label>Email
          <input type="email" required value={form.email}
                 onChange={(e) => setForm({ ...form, email: e.target.value })} />
        </label>
        <label>Password
          <input type="password" required value={form.password}
                 onChange={(e) => setForm({ ...form, password: e.target.value })} />
        </label>
        {error && <p className="error">{error}</p>}
        <button className="btn" type="submit">Log in</button>
      </form>
      <p className="muted">New customer? <Link to="/register">Create an account</Link></p>
      <div className="hint">
        <strong>Demo accounts</strong>
        <div>customer@complaint.com / cust123</div>
        <div>agent1@complaint.com / agent123</div>
        <div>admin@complaint.com / admin123</div>
      </div>
    </div>
  );
}
