import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { legalService } from '../services/legalService';
import { Clock3, MessageSquare, ArrowRight, Trash2 } from 'lucide-react';

export default function History() {
  const [conversations, setConversations] = useState([]);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();

  useEffect(() => {
    legalService.conversations().then((response) => setConversations(response.data)).finally(() => setLoading(false));
  }, []);

  const handleDelete = async (id, event) => {
    event.stopPropagation();
    if (!window.confirm('Delete this conversation?')) return;
    await legalService.deleteConversation(id);
    setConversations((previous) => previous.filter((conversation) => conversation.id !== id));
  };

  return (
    <div className="page page--narrow">
      <div className="page-header">
        <div>
          <div className="eyebrow"><Clock3 size={13} /> History</div>
          <h1 className="page-title">Conversation history</h1>
          <p className="page-subtitle">Browse past sessions and reopen any thread from the same workspace.</p>
        </div>
        <button className="button button--secondary" type="button" onClick={() => navigate('/chat')}>
          <MessageSquare size={16} /> New conversation
        </button>
      </div>

      <div className="stack">
        {loading ? (
          Array(5).fill(0).map((_, index) => <div key={index} className="skeleton" style={{ height: 64 }} />)
        ) : conversations.length === 0 ? (
          <div className="panel">
            <div className="empty-state">
              <div className="empty-state__icon"><MessageSquare size={20} /></div>
              <div>
                <div className="panel__title" style={{ textAlign: 'center' }}>No conversations yet</div>
                <p className="panel__subtitle" style={{ textAlign: 'center' }}>Start a thread and your history will appear here.</p>
              </div>
              <button className="button button--primary" type="button" onClick={() => navigate('/chat')}>Start a conversation</button>
            </div>
          </div>
        ) : (
          conversations.map((conversation) => (
            <button
              key={conversation.id}
              type="button"
              className="list-row"
              onClick={() => navigate(`/chat/${conversation.id}`)}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: 12, minWidth: 0 }}>
                <div className="sidebar__mark" style={{ width: 34, height: 34, borderRadius: 11 }}>
                  <MessageSquare size={16} />
                </div>
                <div style={{ minWidth: 0, textAlign: 'left' }}>
                  <p className="list-row__title" style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{conversation.title}</p>
                  <p className="list-row__meta">
                    {conversation.updatedAt ? new Date(conversation.updatedAt).toLocaleString() : new Date(conversation.createdAt).toLocaleString()}
                  </p>
                </div>
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <button type="button" className="button button--ghost" onClick={(event) => handleDelete(conversation.id, event)}>
                  <Trash2 size={14} /> Delete
                </button>
                <ArrowRight size={16} color="var(--text-soft)" />
              </div>
            </button>
          ))
        )}
      </div>
    </div>
  );
}
