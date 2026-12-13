import { useCallback, useEffect, useRef, useState } from 'react';
import { documentService } from '../services/documentService';
import { AlertCircle, CheckCircle, Clock, FileText, RefreshCw, Trash2, Upload, X } from 'lucide-react';

function StatusBadge({ status }) {
  const map = {
    READY: { icon: CheckCircle, label: 'Ready' },
    PROCESSING: { icon: Clock, label: 'Processing' },
    UPLOADED: { icon: Clock, label: 'Uploaded' },
    FAILED: { icon: AlertCircle, label: 'Failed' },
  };
  const item = map[status] || map.UPLOADED;
  const Icon = item.icon;

  return (
    <span className={`status-pill status-pill--${(status || '').toLowerCase()}`}>
      <Icon size={12} />
      {item.label}
    </span>
  );
}

export default function Documents() {
  const [docs, setDocs] = useState([]);
  const [uploading, setUploading] = useState(false);
  const [loading, setLoading] = useState(true);
  const [dragOver, setDragOver] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const fileInputRef = useRef(null);

  const loadDocs = useCallback(() => {
    documentService.list().then((response) => setDocs(response.data)).finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    loadDocs();
  }, [loadDocs]);

  useEffect(() => {
    const processing = docs.some((document) => document.status === 'PROCESSING' || document.status === 'UPLOADED');
    if (!processing) return undefined;

    const timer = window.setInterval(() => {
      documentService.list().then((response) => setDocs(response.data));
    }, 3000);

    return () => window.clearInterval(timer);
  }, [docs]);

  const handleUpload = async (file) => {
    if (!file) return;
    setUploading(true);
    setError('');
    setSuccess('');

    try {
      await documentService.upload(file);
      setSuccess(`Uploaded ${file.name}. Processing started.`);
      loadDocs();
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Upload failed');
    } finally {
      setUploading(false);
    }
  };

  const handleDelete = async (id, name) => {
    if (!window.confirm(`Delete "${name}"?`)) return;

    try {
      await documentService.delete(id);
      setDocs((previous) => previous.filter((document) => document.id !== id));
    } catch {
      setError('Delete failed');
    }
  };

  const formatSize = (bytes) => {
    if (!bytes) return '—';
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / 1024 / 1024).toFixed(1)} MB`;
  };

  return (
    <div className="page page--narrow">
      <div className="page-header">
        <div>
          <div className="eyebrow"><FileText size={13} /> Documents</div>
          <h1 className="page-title">Document library</h1>
          <p className="page-subtitle">Upload PDFs or DOCX files and keep track of processing status in one clean list.</p>
        </div>
        <button className="button button--secondary" type="button" onClick={loadDocs} disabled={loading || uploading}>
          <RefreshCw size={16} /> Refresh
        </button>
      </div>

      <div
        className="surface"
        style={{ padding: 20, marginBottom: 18, borderStyle: dragOver ? 'solid' : 'solid', borderColor: dragOver ? 'var(--border-strong)' : 'var(--border)' }}
        onDragOver={(event) => { event.preventDefault(); setDragOver(true); }}
        onDragLeave={() => setDragOver(false)}
        onDrop={(event) => {
          event.preventDefault();
          setDragOver(false);
          handleUpload(event.dataTransfer.files[0]);
        }}
        onClick={() => fileInputRef.current?.click()}
      >
        <input
          ref={fileInputRef}
          type="file"
          accept=".pdf,.docx"
          style={{ display: 'none' }}
          onChange={(event) => handleUpload(event.target.files[0])}
        />
        <div style={{ display: 'grid', gap: 10, placeItems: 'center', textAlign: 'center', padding: '28px 16px', cursor: 'pointer' }}>
          <div className="empty-state__icon">
            {uploading ? <RefreshCw size={20} className="spin" /> : <Upload size={20} />}
          </div>
          <div>
            <div className="panel__title">{uploading ? 'Uploading document' : dragOver ? 'Drop to upload' : 'Click or drag and drop a file'}</div>
            <div className="panel__subtitle">PDF or DOCX, up to 25MB.</div>
          </div>
        </div>
      </div>

      {error ? (
        <div className="alert alert--error" style={{ marginBottom: 14 }}>
          <AlertCircle size={16} />
          <span>{error}</span>
          <button type="button" className="icon-button" style={{ marginLeft: 'auto' }} onClick={() => setError('')} aria-label="Dismiss error">
            <X size={14} />
          </button>
        </div>
      ) : null}

      {success ? (
        <div className="alert alert--success" style={{ marginBottom: 14 }}>
          <CheckCircle size={16} />
          <span>{success}</span>
          <button type="button" className="icon-button" style={{ marginLeft: 'auto' }} onClick={() => setSuccess('')} aria-label="Dismiss success">
            <X size={14} />
          </button>
        </div>
      ) : null}

      <div className="table-shell">
        <table className="data-table">
          <thead>
            <tr>
              {['Name', 'Type', 'Pages', 'Size', 'Status', 'Uploaded', 'Actions'].map((heading) => (
                <th key={heading}>{heading}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {loading ? (
              Array(4).fill(0).map((_, index) => (
                <tr key={index}>
                  <td colSpan={7} style={{ padding: 14 }}><div className="skeleton" style={{ height: 18 }} /></td>
                </tr>
              ))
            ) : docs.length === 0 ? (
              <tr>
                <td colSpan={7} style={{ padding: 24 }}>
                  <div className="empty-state" style={{ minHeight: 180 }}>
                    <div className="empty-state__icon"><Upload size={20} /></div>
                    <div>
                      <div className="panel__title" style={{ textAlign: 'center' }}>No documents uploaded yet</div>
                      <p className="panel__subtitle" style={{ textAlign: 'center' }}>Add a file to ground your chat responses.</p>
                    </div>
                    <button className="button button--primary" type="button" onClick={() => fileInputRef.current?.click()}>
                      Upload document
                    </button>
                  </div>
                </td>
              </tr>
            ) : (
              docs.map((document) => (
                <tr key={document.id} className="table-row">
                  <td>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
                      <FileText size={16} color="var(--text-soft)" />
                      <span style={{ fontSize: 14, fontWeight: 650, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{document.fileName}</span>
                    </div>
                  </td>
                  <td>{document.fileType?.includes('pdf') ? 'PDF' : 'DOCX'}</td>
                  <td>{document.pageCount ?? '—'}</td>
                  <td>{formatSize(document.fileSize)}</td>
                  <td><StatusBadge status={document.status} /></td>
                  <td>{document.createdAt ? new Date(document.createdAt).toLocaleDateString() : '—'}</td>
                  <td>
                    <button type="button" className="button button--ghost" onClick={() => handleDelete(document.id, document.fileName)}>
                      <Trash2 size={14} /> Delete
                    </button>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
