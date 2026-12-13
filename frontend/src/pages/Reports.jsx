import { useEffect, useState } from 'react';
import { legalService } from '../services/legalService';
import { reportService } from '../services/reportService';
import { Download, FileBarChart, MessageSquare, Clock3 } from 'lucide-react';

export default function Reports() {
  const [conversations, setConversations] = useState([]);
  const [reports, setReports] = useState([]);
  const [loading, setLoading] = useState(true);
  const [generating, setGenerating] = useState(null);

  useEffect(() => {
    Promise.all([
      legalService.conversations().then((response) => setConversations(response.data)),
      reportService.list().then((response) => setReports(response.data)),
    ]).finally(() => setLoading(false));
  }, []);

  const generate = async (conversationId) => {
    setGenerating(conversationId);
    try {
      const response = await reportService.generate(conversationId);
      const url = URL.createObjectURL(response.data);
      const link = document.createElement('a');
      link.href = url;
      link.download = `legalai-report-${conversationId}.pdf`;
      link.click();
      URL.revokeObjectURL(url);
      const refreshed = await reportService.list();
      setReports(refreshed.data);
    } catch {
      window.alert('Failed to generate report');
    } finally {
      setGenerating(null);
    }
  };

  return (
    <div className="page page--narrow">
      <div className="page-header">
        <div>
          <div className="eyebrow"><FileBarChart size={13} /> Reports</div>
          <h1 className="page-title">PDF reports</h1>
          <p className="page-subtitle">Generate downloadable reports from your legal conversations and review prior exports.</p>
        </div>
      </div>

      <div className="panel" style={{ marginBottom: 20 }}>
        <div className="panel__header">
          <div>
            <h2 className="panel__title">Generate from a conversation</h2>
            <p className="panel__subtitle">Pick a saved thread and export a polished PDF report.</p>
          </div>
        </div>

        <div className="stack">
          {loading ? (
            Array(3).fill(0).map((_, index) => <div key={index} className="skeleton" style={{ height: 60 }} />)
          ) : conversations.length === 0 ? (
            <div className="empty-state" style={{ minHeight: 160 }}>
              <div className="empty-state__icon"><MessageSquare size={20} /></div>
              <div>
                <div className="panel__title" style={{ textAlign: 'center' }}>No conversations yet</div>
                <p className="panel__subtitle" style={{ textAlign: 'center' }}>Start a conversation first, then export a report from it.</p>
              </div>
            </div>
          ) : (
            conversations.map((conversation) => (
              <div key={conversation.id} className="list-row">
                <div style={{ minWidth: 0 }}>
                  <p className="list-row__title" style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{conversation.title}</p>
                  <p className="list-row__meta">
                    {conversation.createdAt ? new Date(conversation.createdAt).toLocaleDateString() : '—'}
                  </p>
                </div>
                <button
                  type="button"
                  className="button button--secondary"
                  onClick={() => generate(conversation.id)}
                  disabled={generating === conversation.id}
                >
                  <Download size={16} />
                  {generating === conversation.id ? 'Generating...' : 'PDF report'}
                </button>
              </div>
            ))
          )}
        </div>
      </div>

      {reports.length > 0 ? (
        <div className="panel">
          <div className="panel__header">
            <div>
              <h2 className="panel__title">Generated reports</h2>
              <p className="panel__subtitle">Recently exported PDFs.</p>
            </div>
          </div>

          <div className="stack">
            {reports.map((report) => (
              <div key={report.id} className="list-row">
                <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                  <div className="sidebar__mark" style={{ width: 32, height: 32, borderRadius: 10 }}>
                    <FileBarChart size={16} />
                  </div>
                  <div>
                    <p className="list-row__title">{report.title}</p>
                    <p className="list-row__meta">
                      <Clock3 size={11} style={{ display: 'inline', marginRight: 4 }} />
                      {report.createdAt ? new Date(report.createdAt).toLocaleString() : '—'}
                    </p>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      ) : null}
    </div>
  );
}
