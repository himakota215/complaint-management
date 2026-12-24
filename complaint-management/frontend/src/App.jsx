import { Navigate, NavLink, Route, Routes } from 'react-router-dom';
import { useAuth } from './AuthContext.jsx';
import Login from './pages/Login.jsx';
import Register from './pages/Register.jsx';
import Complaints from './pages/Complaints.jsx';
import NewComplaint from './pages/NewComplaint.jsx';
import Dashboard from './pages/Dashboard.jsx';

function Protected({ roles, children }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (roles && !roles.includes(user.role)) return <Navigate to="/" replace />;
  return children;
}

function Navbar() {
  const { user, logout } = useAuth();
  if (!user) return null;
  return (
    <header className="nav">
      <strong className="brand">Complaint Management</strong>
      <nav>
        <NavLink to="/" end>Complaints</NavLink>
        {user.role === 'CUSTOMER' && <NavLink to="/new">New complaint</NavLink>}
        {user.role !== 'CUSTOMER' && <NavLink to="/dashboard">Dashboard</NavLink>}
      </nav>
      <div className="nav-user">
        <span>{user.name} <small className="role">{user.role}</small></span>
        <button className="btn ghost" onClick={logout}>Log out</button>
      </div>
    </header>
  );
}

export default function App() {
  return (
    <>
      <Navbar />
      <main className="page">
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="/" element={<Protected><Complaints /></Protected>} />
          <Route path="/new" element={<Protected roles={['CUSTOMER']}><NewComplaint /></Protected>} />
          <Route path="/dashboard" element={<Protected roles={['AGENT', 'ADMIN']}><Dashboard /></Protected>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </>
  );
}
