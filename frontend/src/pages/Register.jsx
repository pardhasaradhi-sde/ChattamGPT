import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Scale, Mail, Lock, User, Eye, EyeOff, AlertCircle, ArrowRight, Sparkles } from 'lucide-react';

export default function Register() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ name: '', email: '', password: '' });
  const [showPass, setShowPass] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true); setError('');
    try {
      await register(form);
      navigate('/dashboard');
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed');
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
            <p className="auth-brand__copy">Build your legal workspace</p>
          </div>
        </div>

        <div className="auth-hero">
          <div className="eyebrow"><Sparkles size={13} /> Create your account</div>
          <h1>Start a clean, focused workspace for legal research.</h1>
          <p>
            Keep every conversation, document, and report in a single place with grounded answers and restrained design.
          </p>
          <div className="auth-hero__chips">
            {['Conversation memory', 'Source citations', 'Document upload', 'Report generation'].map((label) => (
              <span key={label} className="chip">{label}</span>
            ))}
          </div>
        </div>

        <div className="stack">
          <div className="list-row">
            <div>
              <p className="list-row__title">Create once</p>
              <p className="list-row__meta">Your workspace stays consistent across pages and devices.</p>
            </div>
          </div>
          <div className="list-row">
            <div>
              <p className="list-row__title">Use the same tools</p>
              <p className="list-row__meta">No mock data, no duplicate flows, no unnecessary UI noise.</p>
            </div>
          </div>
        </div>
      </section>

      <aside className="auth-shell__panel">
        <div className="auth-card">
          <div className="eyebrow">Register</div>
          <h2 className="panel__title" style={{ fontSize: 22, marginBottom: 8 }}>Create account</h2>
          <p className="panel__subtitle" style={{ marginBottom: 20 }}>
            Use a name, email, and password to begin.
          </p>

          {error && (
            <div className="alert alert--error" style={{ marginBottom: 16 }}>
              <AlertCircle size={16} style={{ flex: 'none', marginTop: 2 }} />
              <span>{error}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} className="auth-form">
            {[
              { key: 'name', label: 'Full name', icon: User, type: 'text', placeholder: 'John Doe', id: 'reg-name' },
              { key: 'email', label: 'Email', icon: Mail, type: 'email', placeholder: 'you@example.com', id: 'reg-email' },
            ].map(({ key, label, icon: Icon, type, placeholder, id }) => (
              <label className="auth-field" key={key}>
                <span className="auth-label">{label}</span>
                <div className="auth-input-shell">
                  <Icon size={16} className="auth-input-icon" />
                  <input
                    id={id}
                    className="field"
                    type={type}
                    placeholder={placeholder}
                    value={form[key]}
                    onChange={(e) => setForm({ ...form, [key]: e.target.value })}
                    required
                  />
                </div>
              </label>
            ))}

            <label className="auth-field">
              <span className="auth-label">Password</span>
              <div className="auth-input-shell">
                <Lock size={16} className="auth-input-icon" />
                <input
                  id="reg-password"
                  className="field"
                  type={showPass ? 'text' : 'password'}
                  placeholder="Minimum 6 characters"
                  value={form.password}
                  onChange={(e) => setForm({ ...form, password: e.target.value })}
                  required
                  minLength={6}
                />
                <button type="button" className="auth-toggle" onClick={() => setShowPass(!showPass)} aria-label={showPass ? 'Hide password' : 'Show password'}>
                  {showPass ? <EyeOff size={16} /> : <Eye size={16} />}
                </button>
              </div>
            </label>

            <button id="reg-submit" type="submit" className="button button--primary" disabled={loading} style={{ width: '100%', minHeight: 46 }}>
              {loading ? 'Creating account...' : <><span>Create account</span><ArrowRight size={16} /></>}
            </button>
          </form>

          <p style={{ textAlign: 'center', marginTop: 16, fontSize: 13, color: 'var(--text-muted)' }}>
            Already have an account? <Link to="/login" style={{ fontWeight: 700, textDecoration: 'none' }}>Sign in</Link>
          </p>
        </div>
      </aside>
    </div>
  );
}
