import { useEffect, useState } from 'react';
import { Menu, X } from 'lucide-react';
import Sidebar from './Sidebar';

export default function WorkspaceShell({ children }) {
  const [sidebarOpen, setSidebarOpen] = useState(false);

  useEffect(() => {
    document.body.style.overflow = sidebarOpen ? 'hidden' : '';
    return () => {
      document.body.style.overflow = '';
    };
  }, [sidebarOpen]);

  return (
    <div className="layout-shell">
      <div className={`drawer-backdrop ${sidebarOpen ? '' : 'drawer-backdrop--hidden'}`} onClick={() => setSidebarOpen(false)} />
      <Sidebar open={sidebarOpen} onClose={() => setSidebarOpen(false)} />
      <div className="main-content">
        <div className="shell-topbar">
          <button className="icon-button mobile-only" type="button" onClick={() => setSidebarOpen(true)} aria-label="Open navigation">
            <Menu size={18} />
          </button>
          <div>
            <div className="eyebrow" style={{ marginBottom: 4 }}>LegalAI Workspace</div>
            <div className="text-muted" style={{ fontSize: 13 }}>Calm, grounded legal assistance</div>
          </div>
          <button className="icon-button mobile-only" type="button" onClick={() => setSidebarOpen(false)} aria-label="Close navigation">
            <X size={18} />
          </button>
        </div>
        <div className="workspace-surface">{children}</div>
      </div>
    </div>
  );
}
