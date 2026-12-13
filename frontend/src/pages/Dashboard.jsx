import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { documentService } from '../services/documentService';
import { legalService } from '../services/legalService';
import {
  MessageSquare,
  FileText,
  History,
  ArrowRight,
  Sparkles,
  PenLine,
  FileBarChart,
  ChevronRight,
} from 'lucide-react';

export default function Dashboard() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [docs, setDocs] = useState([]);
  const [conversations, setConversations] = useState([]);
  const [loading, setLoading] = useState(true);
  const [starterPrompt, setStarterPrompt] = useState('');

  useEffect(() => {
    Promise.allSettled([
      documentService.list(),
      legalService.conversations(),
    ]).then(([documentsResult, conversationsResult]) => {
      if (documentsResult.status === 'fulfilled') setDocs(documentsResult.value.data);
      if (conversationsResult.status === 'fulfilled') setConversations(conversationsResult.value.data);
    }).finally(() => setLoading(false));
  }, []);

  const quickActions = [
    { label: 'Analyze a document', icon: FileText, path: '/documents' },
    { label: 'Start a conversation', icon: MessageSquare, path: '/chat' },
    { label: 'Review history', icon: History, path: '/history' },
    { label: 'Generate a report', icon: FileBarChart, path: '/reports' },
  ];

  const suggestions = [
    'Summarize my latest upload',
    'What are the key risks in this clause?',
    'Compare the document against my previous chat',
    'Prepare a concise report from this conversation',
  ];

  const startConversation = () => {
    if (starterPrompt.trim()) {
      sessionStorage.setItem('legalai:starter-prompt', starterPrompt.trim());
    } else {
      sessionStorage.removeItem('legalai:starter-prompt');
    }
    navigate('/chat');
  };

  const recentDocs = docs.slice(0, 4);
  const recentConversations = conversations.slice(0, 4);
  const readyDocs = docs.filter((doc) => doc.status === 'READY').length;
  const processingDocs = docs.filter((doc) => doc.status === 'PROCESSING').length;

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <div className="eyebrow"><Sparkles size={13} /> Workspace home</div>
          <h1 className="page-title">Good {new Date().getHours() < 12 ? 'morning' : new Date().getHours() < 18 ? 'afternoon' : 'evening'}, {user?.name?.split(' ')[0]}.</h1>
          <p className="page-subtitle">
            Ask a question, continue a conversation, or bring in a document. The workspace stays focused and calm.
          </p>
        </div>
        <button className="button button--secondary" type="button" onClick={() => navigate('/chat')}>
          <PenLine size={16} /> New conversation
        </button>
      </div>

      <div className="hero-panel" style={{ marginBottom: 20 }}>
        <div>
          <h2 className="hero-panel__heading">What would you like to work on?</h2>
          <p className="hero-panel__copy">
            Keep the conversation centered on the work. Type a starting prompt and move straight into chat.
          </p>
        </div>

        <div className="hero-compose">
          <textarea
            className="hero-compose__input"
            placeholder="Ask about a document, compare arguments, summarize a case, or generate a report..."
            value={starterPrompt}
            onChange={(e) => setStarterPrompt(e.target.value)}
            rows={4}
          />
          <div className="hero-compose__actions">
            <div className="hero-compose__chips">
              {suggestions.map((item) => (
                <button key={item} type="button" className="chip" onClick={() => setStarterPrompt(item)}>
                  {item}
                </button>
              ))}
            </div>
            <button type="button" className="button button--primary" onClick={startConversation}>
              Start chat <ArrowRight size={16} />
            </button>
          </div>
        </div>
      </div>

      <div className="section-grid" style={{ marginBottom: 20 }}>
        <div className="panel" style={{ gridColumn: 'span 8' }}>
          <div className="panel__header">
            <div>
              <h2 className="panel__title">Recent conversations</h2>
              <p className="panel__subtitle">Continue where you left off.</p>
            </div>
            <button className="button button--ghost" type="button" onClick={() => navigate('/history')}>
              View all <ChevronRight size={16} />
            </button>
          </div>

          <div className="stack">
            {loading ? (
              Array(4).fill(0).map((_, index) => <div key={index} className="skeleton" style={{ height: 62 }} />)
            ) : recentConversations.length === 0 ? (
              <div className="empty-state" style={{ minHeight: 180 }}>
                <div className="empty-state__icon"><MessageSquare size={20} /></div>
                <div>
                  <div className="panel__title" style={{ textAlign: 'center' }}>No conversations yet</div>
                  <p className="panel__subtitle" style={{ textAlign: 'center' }}>Start a conversation to begin building your workspace history.</p>
                </div>
                <button className="button button--primary" type="button" onClick={() => navigate('/chat')}>Start a conversation</button>
              </div>
            ) : (
              recentConversations.map((conversation) => (
                <button key={conversation.id} type="button" className="list-row" onClick={() => navigate(`/chat/${conversation.id}`)}>
                  <div>
                    <p className="list-row__title">{conversation.title}</p>
                    <p className="list-row__meta">
                      {conversation.updatedAt ? new Date(conversation.updatedAt).toLocaleString() : new Date(conversation.createdAt).toLocaleString()}
                    </p>
                  </div>
                  <ArrowRight size={16} color="var(--text-soft)" />
                </button>
              ))
            )}
          </div>
        </div>

        <div className="panel" style={{ gridColumn: 'span 4' }}>
          <div className="panel__header">
            <div>
              <h2 className="panel__title">Workspace status</h2>
              <p className="panel__subtitle">Small, useful snapshots.</p>
            </div>
          </div>

          <div className="stack">
            <div className="list-row">
              <div>
                <p className="list-row__title">Documents ready</p>
                <p className="list-row__meta">Documents available for grounded answers.</p>
              </div>
              <div className="panel__title">{loading ? '—' : readyDocs}</div>
            </div>
            <div className="list-row">
              <div>
                <p className="list-row__title">Processing</p>
                <p className="list-row__meta">Files still being indexed.</p>
              </div>
              <div className="panel__title">{loading ? '—' : processingDocs}</div>
            </div>
            <div className="list-row">
              <div>
                <p className="list-row__title">Conversations</p>
                <p className="list-row__meta">Total threads saved in history.</p>
              </div>
              <div className="panel__title">{loading ? '—' : conversations.length}</div>
            </div>
          </div>

          <div style={{ marginTop: 18 }}>
            <button className="button button--secondary" type="button" onClick={() => navigate('/documents')} style={{ width: '100%' }}>
              <FileText size={16} /> Manage documents
            </button>
          </div>
        </div>
      </div>

      <div className="section-grid">
        <div className="panel" style={{ gridColumn: 'span 6' }}>
          <div className="panel__header">
            <div>
              <h2 className="panel__title">Recent documents</h2>
              <p className="panel__subtitle">What is ready for search right now.</p>
            </div>
            <button className="button button--ghost" type="button" onClick={() => navigate('/documents')}>
              View all <ChevronRight size={16} />
            </button>
          </div>

          <div className="stack">
            {loading ? (
              Array(4).fill(0).map((_, index) => <div key={index} className="skeleton" style={{ height: 54 }} />)
            ) : recentDocs.length === 0 ? (
              <div className="empty-state" style={{ minHeight: 160 }}>
                <div className="empty-state__icon"><FileText size={20} /></div>
                <div>
                  <div className="panel__title" style={{ textAlign: 'center' }}>No documents yet</div>
                  <p className="panel__subtitle" style={{ textAlign: 'center' }}>Upload a PDF or DOCX to ground your conversations.</p>
                </div>
                <button className="button button--primary" type="button" onClick={() => navigate('/documents')}>Upload document</button>
              </div>
            ) : (
              recentDocs.map((doc) => (
                <div key={doc.id} className="list-row">
                  <div style={{ minWidth: 0 }}>
                    <p className="list-row__title" style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{doc.fileName}</p>
                    <p className="list-row__meta">{doc.fileType?.includes('pdf') ? 'PDF' : 'DOCX'} · {doc.pageCount ?? '—'} pages</p>
                  </div>
                  <span className={`status-pill status-pill--${(doc.status || '').toLowerCase()}`}>{doc.status}</span>
                </div>
              ))
            )}
          </div>
        </div>

        <div className="panel" style={{ gridColumn: 'span 6' }}>
          <div className="panel__header">
            <div>
              <h2 className="panel__title">Quick actions</h2>
              <p className="panel__subtitle">Shortcuts to the core workflows.</p>
            </div>
          </div>

          <div className="stack">
            {quickActions.map(({ label, icon: Icon, path }) => (
              <button key={label} type="button" className="list-row" onClick={() => navigate(path)}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                  <div className="sidebar__mark" style={{ width: 32, height: 32, borderRadius: 10 }}>
                    <Icon size={16} />
                  </div>
                  <div>
                    <p className="list-row__title">{label}</p>
                    <p className="list-row__meta">Open the relevant workspace.</p>
                  </div>
                </div>
                <ArrowRight size={16} color="var(--text-soft)" />
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
