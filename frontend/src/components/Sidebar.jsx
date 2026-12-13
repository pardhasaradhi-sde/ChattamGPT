import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import {
  Scale,
  MessageSquare,
  FileText,
  History,
  FileBarChart,
  LayoutDashboard,
  LogOut,
  Shield,
  Plus,
} from 'lucide-react';

const links = [
  { to: '/dashboard', icon: LayoutDashboard, label: 'Home' },
  { to: '/chat', icon: MessageSquare, label: 'New conversation' },
  { to: '/documents', icon: FileText, label: 'Documents' },
  { to: '/history', icon: History, label: 'History' },
  { to: '/reports', icon: FileBarChart, label: 'Reports' },
];

export default function Sidebar({ open = false, onClose }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
    onClose?.();
  };

  const goToChat = () => {
    navigate('/chat');
    onClose?.();
  };

  return (
    <aside className="sidebar" data-open={open}>
      <div className="sidebar__brand">
        <div className="sidebar__mark"><Scale size={18} /></div>
        <div>
          <p className="sidebar__brand-name">LegalAI</p>
          <p className="sidebar__brand-subtitle">Calm legal workspace</p>
        </div>
      </div>

      <div className="sidebar__section">
        <button type="button" className="button button--primary" style={{ width: '100%' }} onClick={goToChat}>
          <Plus size={16} /> New conversation
        </button>
      </div>

      <div className="sidebar__section">
        <div className="sidebar__label">Navigation</div>
        {links.map(({ to, icon: Icon, label }) => (
          <NavLink key={to} to={to} className={({ isActive }) => `sidebar__link ${isActive ? 'sidebar__link--active' : ''}`} onClick={onClose}>
            <Icon size={16} />
            <span>{label}</span>
          </NavLink>
        ))}
        {user?.role === 'ADMIN' && (
          <NavLink to="/admin" className={({ isActive }) => `sidebar__link ${isActive ? 'sidebar__link--active' : ''}`} onClick={onClose}>
            <Shield size={16} />
            <span>Admin</span>
          </NavLink>
        )}
      </div>

      <div className="sidebar__footer">
        <div className="sidebar__profile">
          <div className="sidebar__avatar">{user?.name?.[0]?.toUpperCase() ?? 'U'}</div>
          <div style={{ minWidth: 0 }}>
            <div style={{ color: 'var(--text-strong)', fontSize: 14, fontWeight: 650, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{user?.name}</div>
            <div style={{ color: 'var(--text-muted)', fontSize: 12, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{user?.email}</div>
          </div>
        </div>
        <button type="button" onClick={handleLogout} className="button button--ghost" style={{ width: '100%', marginTop: 12, justifyContent: 'flex-start' }}>
          <LogOut size={16} /> Sign out
        </button>
      </div>
    </aside>
  );
}
