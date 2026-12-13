import { Navigate, Link } from 'react-router-dom';
import { ArrowRight, FileText, MessageSquare, ShieldCheck, Sparkles, Scale } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

const chips = [
  'Ask about a contract',
  'Review a legal document',
  'Summarize a conversation',
  'Generate a report',
];

const samples = [
  { icon: MessageSquare, title: 'Start a conversation', text: 'Open the chat workspace and ask a question grounded in your uploaded documents.' },
  { icon: FileText, title: 'Upload a document', text: 'Add PDFs or DOCX files and keep your research in one place.' },
  { icon: ShieldCheck, title: 'Work with confidence', text: 'Use citations, feedback, and report generation in a calm, focused workflow.' },
];

export default function Landing() {
  const { user } = useAuth();

  if (user) {
    return <Navigate to="/dashboard" replace />;
  }

  return (
    <div className="auth-shell">
      <section className="auth-shell__intro">
        <div className="auth-brand">
          <div className="auth-brand__mark"><Scale size={20} /></div>
          <div>
            <p className="auth-brand__name">LegalAI</p>
            <p className="auth-brand__copy">Calm legal workspace for grounded answers</p>
          </div>
        </div>

        <div className="auth-hero">
          <div className="eyebrow"><Sparkles size={13} /> Productive AI workspace</div>
          <h1>Work through legal questions with clarity, not noise.</h1>
          <p>
            Keep documents, conversations, citations, and reports in one focused workspace. The interface stays quiet so the reasoning stays clear.
          </p>
          <div className="auth-hero__chips">
            {chips.map((chip) => (
              <span key={chip} className="chip">{chip}</span>
            ))}
          </div>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10 }}>
            <Link className="button button--primary" to="/login">Sign in <ArrowRight size={16} /></Link>
            <Link className="button button--secondary" to="/register">Create account</Link>
          </div>
        </div>

        <div className="stack">
          {samples.map(({ icon: Icon, title, text }) => (
            <div className="list-row" key={title}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <div className="sidebar__mark" style={{ width: 32, height: 32, borderRadius: 10 }}><Icon size={16} /></div>
                <div>
                  <p className="list-row__title">{title}</p>
                  <p className="list-row__meta">{text}</p>
                </div>
              </div>
            </div>
          ))}
        </div>
      </section>

      <aside className="auth-shell__panel">
        <div className="auth-card">
          <div className="eyebrow">Primary action</div>
          <div className="panel__title" style={{ fontSize: 22, marginBottom: 8 }}>Start the workspace</div>
          <p className="panel__subtitle" style={{ marginBottom: 18 }}>
            Sign in to continue your documents, conversations, and reports.
          </p>
          <div className="stack">
            <Link className="button button--primary" to="/login">Sign in</Link>
            <Link className="button button--secondary" to="/register">Create account</Link>
          </div>
        </div>
      </aside>
    </div>
  );
}
