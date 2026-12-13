import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Scale, Mail, Lock, Eye, EyeOff, AlertCircle, ShieldCheck, ArrowRight } from 'lucide-react';

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ email: '', password: '' });
  const [showPass, setShowPass] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true); setError('');
    try {
      await login(form);
      navigate('/dashboard');
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid credentials');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-shell">
      <section className="auth-shell__intro">
        <div className="auth-brand">
          <div className="auth-brand__mark"><Scale size={20} /></div>
          <div>
            <p className="auth-brand__name">LegalAI</p>
            <p className="auth-brand__copy">Grounded legal workspace</p>
          </div>
        </div>

        <div className="auth-hero">
          <div className="eyebrow"><ShieldCheck size={13} /> Secure access</div>
          <h1>Sign in to continue your conversations and documents.</h1>
          <p>
            Keep your legal work in one focused environment with citations, reports, and document search built in.
          </p>
          <div className="auth-hero__chips">
            {['Document-aware answers', 'Conversation history', 'PDF reports', 'Role-aware access'].map((label) => (
              <span key={label} className="chip">{label}</span>
            ))}
          </div>
        </div>

        <div className="stack">
          <div className="list-row">
            <div>
              <p className="list-row__title">Fast access</p>
              <p className="list-row__meta">Return to your workspace without recreating context.</p>
            </div>
          </div>
          <div className="list-row">
            <div>
              <p className="list-row__title">Clear hierarchy</p>
              <p className="list-row__meta">The interface stays minimal so the answer stays visible.</p>
            </div>
          </div>
        </div>
      </section>

      <aside className="auth-shell__panel">
        <div className="auth-card">
          <div className="eyebrow">Sign in</div>
          <h2 className="panel__title" style={{ fontSize: 22, marginBottom: 8 }}>Welcome back</h2>
          <p className="panel__subtitle" style={{ marginBottom: 20 }}>
            Use your email and password to enter the workspace.
          </p>

          {error && (
            <div className="alert alert--error" style={{ marginBottom: 16 }}>
              <AlertCircle size={16} style={{ flex: 'none', marginTop: 2 }} />
              <span>{error}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} className="auth-form">
            <label className="auth-field">
              <span className="auth-label">Email</span>
              <div className="auth-input-shell">
                <Mail size={16} className="auth-input-icon" />
                <input
                  id="login-email"
                  className="field"
                  type="email"
                  placeholder="you@example.com"
                  value={form.email}
                  onChange={(e) => setForm({ ...form, email: e.target.value })}
                  required
                />
              </div>
            </label>

            <label className="auth-field">
              <span className="auth-label">Password</span>
              <div className="auth-input-shell">
                <Lock size={16} className="auth-input-icon" />
                <input
                  id="login-password"
                  className="field"
                  type={showPass ? 'text' : 'password'}
                  placeholder="••••••••"
                  value={form.password}
                  onChange={(e) => setForm({ ...form, password: e.target.value })}
                  required
                />
                <button type="button" className="auth-toggle" onClick={() => setShowPass(!showPass)} aria-label={showPass ? 'Hide password' : 'Show password'}>
                  {showPass ? <EyeOff size={16} /> : <Eye size={16} />}
                </button>
              </div>
            </label>

            <button id="login-submit" type="submit" className="button button--primary" disabled={loading} style={{ width: '100%', minHeight: 46 }}>
              {loading ? 'Signing in...' : <><span>Sign in</span><ArrowRight size={16} /></>}
            </button>
          </form>

          <p style={{ textAlign: 'center', marginTop: 16, fontSize: 13, color: 'var(--text-muted)' }}>
            Don&apos;t have an account? <Link to="/register" style={{ fontWeight: 700, textDecoration: 'none' }}>Create one</Link>
          </p>
        </div>
      </aside>
    </div>
  );
}
