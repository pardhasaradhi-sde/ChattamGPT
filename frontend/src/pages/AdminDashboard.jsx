import { useEffect, useState } from 'react';
import api from '../services/api';
import {
  AlertTriangle,
  BarChart3,
  CheckCircle,
  FileText,
  MessageSquare,
  ThumbsDown,
  ThumbsUp,
  Users,
} from 'lucide-react';

export default function AdminDashboard() {
  const [analytics, setAnalytics] = useState(null);
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [tab, setTab] = useState('analytics');

  useEffect(() => {
    Promise.all([
      api.get('/admin/analytics').then((response) => setAnalytics(response.data)),
      api.get('/admin/users').then((response) => setUsers(response.data)),
    ]).finally(() => setLoading(false));
  }, []);

  const deleteUser = async (id) => {
    if (!window.confirm('Delete this user?')) return;
    await api.delete(`/admin/users/${id}`);
    setUsers((previous) => previous.filter((user) => user.id !== id));
  };

  const statItems = analytics ? [
    { label: 'Total users', value: analytics.totalUsers, icon: Users },
    { label: 'Documents', value: analytics.totalDocuments, icon: FileText },
    { label: 'Ready', value: analytics.readyDocuments, icon: CheckCircle },
    { label: 'Failed', value: analytics.failedDocuments, icon: AlertTriangle },
    { label: 'Conversations', value: analytics.totalConversations, icon: MessageSquare },
    { label: 'Messages', value: analytics.totalMessages, icon: BarChart3 },
    { label: 'Helpful', value: analytics.helpfulFeedback, icon: ThumbsUp },
    { label: 'Not helpful', value: analytics.notHelpfulFeedback, icon: ThumbsDown },
  ] : [];

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <div className="eyebrow"><BarChart3 size={13} /> Admin</div>
          <h1 className="page-title">Platform analytics</h1>
          <p className="page-subtitle">Review usage and manage users without leaving the same workspace language.</p>
        </div>
      </div>

      <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, marginBottom: 20 }}>
        {['analytics', 'users'].map((value) => (
          <button
            key={value}
            type="button"
            onClick={() => setTab(value)}
            className={`chip ${tab === value ? 'chip--active' : ''}`}
            style={{ textTransform: 'capitalize' }}
          >
            {value}
          </button>
        ))}
      </div>

      {tab === 'analytics' ? (
        <div className="section-grid">
          {loading ? (
            Array(8).fill(0).map((_, index) => <div key={index} className="panel skeleton" style={{ height: 96 }} />)
          ) : (
            statItems.map(({ label, value, icon: Icon }) => (
              <div key={label} className="panel" style={{ gridColumn: 'span 3' }}>
                <div style={{ display: 'flex', alignItems: 'start', justifyContent: 'space-between', gap: 12 }}>
                  <div>
                    <div className="eyebrow" style={{ marginBottom: 8 }}>{label}</div>
                    <div className="panel__title" style={{ fontSize: 28 }}>{value}</div>
                  </div>
                  <div className="sidebar__mark" style={{ width: 36, height: 36, borderRadius: 12 }}>
                    <Icon size={18} />
                  </div>
                </div>
              </div>
            ))
          )}
        </div>
      ) : null}

      {tab === 'users' ? (
        <div className="table-shell">
          <table className="data-table">
            <thead>
              <tr>
                {['ID', 'Name', 'Email', 'Role', 'Actions'].map((heading) => (
                  <th key={heading}>{heading}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {loading ? (
                Array(3).fill(0).map((_, index) => (
                  <tr key={index}>
                    <td colSpan={5} style={{ padding: 14 }}><div className="skeleton" style={{ height: 18 }} /></td>
                  </tr>
                ))
              ) : users.length === 0 ? (
                <tr>
                  <td colSpan={5} style={{ padding: 24 }}>
                    <div className="empty-state" style={{ minHeight: 180 }}>
                      <div className="empty-state__icon"><Users size={20} /></div>
                      <div>
                        <div className="panel__title" style={{ textAlign: 'center' }}>No users found</div>
                        <p className="panel__subtitle" style={{ textAlign: 'center' }}>User management will appear here once accounts exist.</p>
                      </div>
                    </div>
                  </td>
                </tr>
              ) : (
                users.map((user) => (
                  <tr key={user.id} className="table-row">
                    <td>#{user.id}</td>
                    <td>{user.name}</td>
                    <td style={{ color: 'var(--text-muted)' }}>{user.email}</td>
                    <td>
                      <span className="badge" style={{ background: user.role === 'ADMIN' ? 'rgba(154,107,31,0.10)' : 'rgba(31,42,36,0.08)', color: 'var(--text)' }}>
                        {user.role}
                      </span>
                    </td>
                    <td>
                      {user.role !== 'ADMIN' ? (
                        <button type="button" className="button button--ghost" onClick={() => deleteUser(user.id)}>
                          Delete
                        </button>
                      ) : (
                        <span className="text-muted" style={{ fontSize: 13 }}>Protected</span>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      ) : null}
    </div>
  );
}
