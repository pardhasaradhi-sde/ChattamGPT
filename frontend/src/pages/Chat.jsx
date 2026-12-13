import { useEffect, useRef, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { legalService } from '../services/legalService';
import { documentService } from '../services/documentService';
import { reportService } from '../services/reportService';
import {
  Bot,
  ChevronDown,
  ChevronUp,
  Download,
  FileText,
  Loader,
  MessageSquare,
  Plus,
  Send,
  ThumbsDown,
  ThumbsUp,
  X,
  BookOpen,
  Sparkles,
} from 'lucide-react';

function CitationCard({ citation, onView }) {
  return (
    <button type="button" className="citation-card" onClick={() => onView(citation)}>
      <BookOpen size={13} />
      <span style={{ fontWeight: 650 }}>{citation.documentName}</span>
      {citation.pageNumber ? <span className="text-muted">Page {citation.pageNumber}</span> : null}
      {citation.sectionTitle ? <span className="text-muted">{citation.sectionTitle}</span> : null}
    </button>
  );
}

function CitationModal({ citation, onClose }) {
  if (!citation) return null;

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" onClick={(event) => event.stopPropagation()}>
        <div className="modal__header">
          <div>
            <h3 className="modal__title">Citation details</h3>
            <p className="panel__subtitle">Source context for the selected excerpt.</p>
          </div>
          <button type="button" className="icon-button" onClick={onClose} aria-label="Close citation details">
            <X size={16} />
          </button>
        </div>

        <div className="modal__body">
          <div>
            <div className="auth-label">Document</div>
            <div className="panel__title" style={{ marginTop: 4 }}>{citation.documentName}</div>
          </div>
          {citation.pageNumber ? (
            <div>
              <div className="auth-label">Page</div>
              <div className="panel__title" style={{ marginTop: 4 }}>{citation.pageNumber}</div>
            </div>
          ) : null}
          {citation.sectionTitle ? (
            <div>
              <div className="auth-label">Section</div>
              <div className="panel__title" style={{ marginTop: 4 }}>{citation.sectionTitle}</div>
            </div>
          ) : null}
          {citation.quotedText ? (
            <div>
              <div className="auth-label">Excerpt</div>
              <div className="surface" style={{ marginTop: 8, padding: 14, lineHeight: 1.7, fontSize: 14, color: 'var(--text-muted)' }}>
                “{citation.quotedText}”
              </div>
            </div>
          ) : null}
        </div>
      </div>
    </div>
  );
}

function Message({ msg, onFeedback, onViewCitation }) {
  const isUser = msg.role === 'USER';
  const [showCitations, setShowCitations] = useState(true);

  return (
    <div className={`message ${isUser ? 'message--user' : 'message--assistant'} fade-in`}>
      <div className="message__row">
        <div className="message__avatar">
          {isUser ? <Sparkles size={15} /> : <Bot size={15} />}
        </div>
        <div className="message__bubble">
          <div className="message__content">{msg.content}</div>
        </div>
      </div>

      {!isUser && msg.citations?.length > 0 && (
        <div className="message__meta">
          <button type="button" className="message__source-toggle" onClick={() => setShowCitations((value) => !value)}>
            <BookOpen size={12} />
            {msg.citations.length} source{msg.citations.length > 1 ? 's' : ''}
            {showCitations ? <ChevronUp size={12} /> : <ChevronDown size={12} />}
          </button>
          {showCitations && (
            <div className="source-grid">
              {msg.citations.map((citation, index) => (
                <CitationCard key={index} citation={citation} onView={onViewCitation} />
              ))}
            </div>
          )}
        </div>
      )}

      {!isUser && msg.id ? (
        <div className="message__meta">
          <div className="message__actions">
            <button type="button" className="button button--ghost" onClick={() => onFeedback(msg.id, 'HELPFUL')}>
              <ThumbsUp size={14} /> Helpful
            </button>
            <button type="button" className="button button--ghost" onClick={() => onFeedback(msg.id, 'NOT_HELPFUL')}>
              <ThumbsDown size={14} /> Not helpful
            </button>
          </div>
        </div>
      ) : null}
    </div>
  );
}

export default function Chat() {
  const { id: convId } = useParams();
  const navigate = useNavigate();
  const [messages, setMessages] = useState([]);
  const [question, setQuestion] = useState('');
  const [loading, setLoading] = useState(false);
  const [loadingConv, setLoadingConv] = useState(false);
  const [currentConvId, setCurrentConvId] = useState(convId ? Number(convId) : null);
  const [docs, setDocs] = useState([]);
  const [selectedDocs, setSelectedDocs] = useState([]);
  const [showDocPicker, setShowDocPicker] = useState(false);
  const [viewCitation, setViewCitation] = useState(null);
  const [error, setError] = useState('');
  const messagesEndRef = useRef(null);

  useEffect(() => {
    documentService.list().then((response) => {
      setDocs(response.data.filter((document) => document.status === 'READY'));
    });
  }, []);

  useEffect(() => {
    const draft = sessionStorage.getItem('legalai:starter-prompt');
    if (draft) {
      setQuestion(draft);
      sessionStorage.removeItem('legalai:starter-prompt');
    }
  }, []);

  useEffect(() => {
    if (!convId) return;

    setLoadingConv(true);
    legalService.conversation(convId)
      .then((response) => {
        const conv = response.data;
        const msgs = (conv.messages || []).map((message) => ({
          id: message.id,
          role: message.role,
          content: message.content,
          citations: message.citations || [],
        }));
        setMessages(msgs);
        setCurrentConvId(conv.id);
      })
      .catch(() => navigate('/chat'))
      .finally(() => setLoadingConv(false));
  }, [convId, navigate]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const handleSend = async () => {
    if (!question.trim() || loading) return;

    const prompt = question.trim();
    setQuestion('');
    setError('');
    setMessages((previous) => [...previous, { role: 'USER', content: prompt, citations: [] }]);
    setLoading(true);

    try {
      const response = await legalService.query({
        conversationId: currentConvId,
        question: prompt,
        documentIds: selectedDocs,
      });
      const data = response.data;
      if (!currentConvId) setCurrentConvId(data.conversationId);
      setMessages((previous) => [...previous, {
        id: data.messageId,
        role: 'ASSISTANT',
        content: data.answer,
        citations: data.citations || [],
      }]);

      if (data.disclaimer) {
        setMessages((previous) => [...previous, {
          role: 'SYSTEM',
          content: data.disclaimer,
          citations: [],
        }]);
      }
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Failed to get response');
      setMessages((previous) => previous.slice(0, -1));
    } finally {
      setLoading(false);
    }
  };

  const handleFeedback = async (messageId, rating) => {
    try {
      await legalService.submitFeedback({ messageId, rating });
    } catch {
      // Keep the UI quiet on feedback failures.
    }
  };

  const handleReport = async () => {
    if (!currentConvId) return;

    try {
      const response = await reportService.generate(currentConvId);
      const url = URL.createObjectURL(response.data);
      const link = document.createElement('a');
      link.href = url;
      link.download = 'legalai-report.pdf';
      link.click();
      URL.revokeObjectURL(url);
    } catch {
      setError('Failed to generate report');
    }
  };

  const startNewConversation = () => {
    setMessages([]);
    setQuestion('');
    setCurrentConvId(null);
    setSelectedDocs([]);
    navigate('/chat');
  };

  return (
    <div className="page" style={{ display: 'grid', gridTemplateRows: 'auto auto minmax(0, 1fr) auto', minHeight: '100vh', paddingBottom: 0 }}>
      <div className="page-header" style={{ marginBottom: 14 }}>
        <div>
          <div className="eyebrow"><MessageSquare size={13} /> Conversation</div>
          <h1 className="page-title">LegalAI Chat</h1>
          <p className="page-subtitle">Ask grounded questions, review citations, and keep the workspace quiet.</p>
        </div>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
          <button type="button" className="button button--secondary" onClick={() => setShowDocPicker((value) => !value)}>
            <FileText size={16} /> {selectedDocs.length > 0 ? `${selectedDocs.length} selected` : 'Select documents'}
          </button>
          {currentConvId ? (
            <button type="button" className="button button--secondary" onClick={handleReport}>
              <Download size={16} /> Report
            </button>
          ) : null}
          <button type="button" className="button button--primary" onClick={startNewConversation}>
            <Plus size={16} /> New conversation
          </button>
        </div>
      </div>

      {showDocPicker ? (
        <div className="panel" style={{ marginBottom: 14 }}>
          <div className="panel__header" style={{ marginBottom: 10 }}>
            <div>
              <h2 className="panel__title">Search documents</h2>
              <p className="panel__subtitle">Leave empty to search across all ready documents.</p>
            </div>
          </div>
          <div className="hero-compose" style={{ padding: 14 }}>
            <div className="hero-compose__chips">
              {docs.length === 0 ? (
                <span className="text-muted" style={{ fontSize: 13 }}>No ready documents yet.</span>
              ) : docs.map((document) => {
                const active = selectedDocs.includes(document.id);
                return (
                  <button
                    key={document.id}
                    type="button"
                    className={`chip ${active ? 'chip--active' : ''}`}
                    onClick={() => setSelectedDocs((previous) => previous.includes(document.id)
                      ? previous.filter((id) => id !== document.id)
                      : [...previous, document.id])}
                  >
                    {document.fileName}
                  </button>
                );
              })}
            </div>
          </div>
        </div>
      ) : null}

      <div className="panel" style={{ display: 'grid', gap: 18, overflow: 'hidden', minHeight: 0, marginBottom: 14 }}>
        <div style={{ minHeight: 0, overflowY: 'auto', paddingRight: 4 }}>
          {loadingConv ? (
            <div className="empty-state" style={{ minHeight: 280 }}>
              <div className="loader-ring" />
              <div className="panel__subtitle">Loading conversation...</div>
            </div>
          ) : messages.length === 0 ? (
            <div className="empty-state">
              <div className="empty-state__icon"><Bot size={22} /></div>
              <div>
                <div className="panel__title" style={{ textAlign: 'center' }}>Start a conversation</div>
                <p className="panel__subtitle" style={{ textAlign: 'center' }}>
                  Upload a document, then ask a clear legal question to get grounded responses with citations.
                </p>
              </div>
              <div className="hero-compose__chips" style={{ justifyContent: 'center' }}>
                {[
                  'What are the key risks in this document?',
                  'Summarize the latest upload',
                  'Compare this with my prior conversation',
                ].map((item) => (
                  <button key={item} type="button" className="chip" onClick={() => setQuestion(item)}>
                    {item}
                  </button>
                ))}
              </div>
            </div>
          ) : (
            <div className="message-thread">
              {messages.map((message, index) => (
                message.role === 'SYSTEM' ? (
                  <div key={index} className="alert alert--error">
                    {message.content}
                  </div>
                ) : (
                  <Message
                    key={message.id ?? index}
                    msg={message}
                    onFeedback={handleFeedback}
                    onViewCitation={setViewCitation}
                  />
                )
              ))}
            </div>
          )}

          {loading ? (
            <div className="message message--assistant fade-in" style={{ marginTop: 18 }}>
              <div className="message__row">
                <div className="message__avatar"><Bot size={15} /></div>
                <div className="message__bubble" style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <Loader size={14} className="spin" />
                  <span className="text-muted">Searching documents and generating answer...</span>
                </div>
              </div>
            </div>
          ) : null}
          <div ref={messagesEndRef} />
        </div>
      </div>

      {error ? (
        <div className="alert alert--error" style={{ marginBottom: 14 }}>
          {error}
        </div>
      ) : null}

      <div className="composer">
        <div className="composer__shell">
          <textarea
            id="chat-input"
            className="composer__input"
            placeholder="Message your assistant... Press Enter to send, Shift+Enter for a new line."
            value={question}
            onChange={(event) => setQuestion(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === 'Enter' && !event.shiftKey) {
                event.preventDefault();
                handleSend();
              }
            }}
            rows={3}
          />
          <div className="composer__bar">
            <div className="composer__left">
              <button type="button" className="button button--secondary" onClick={() => setShowDocPicker((value) => !value)}>
                <FileText size={16} /> Attach
              </button>
              <span className="text-muted" style={{ fontSize: 13 }}>
                {selectedDocs.length > 0 ? `${selectedDocs.length} document${selectedDocs.length > 1 ? 's' : ''} selected` : 'No document filter applied'}
              </span>
            </div>
            <div className="composer__right">
              <button type="button" className="button button--secondary" onClick={startNewConversation}>
                Clear
              </button>
              <button
                id="chat-send"
                type="button"
                className="button button--primary"
                onClick={handleSend}
                disabled={!question.trim() || loading}
              >
                {loading ? <Loader size={16} className="spin" /> : <Send size={16} />}
                Send
              </button>
            </div>
          </div>
        </div>
      </div>

      <CitationModal citation={viewCitation} onClose={() => setViewCitation(null)} />
    </div>
  );
}
