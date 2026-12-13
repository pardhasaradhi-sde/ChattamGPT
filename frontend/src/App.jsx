import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';
import Login from './pages/Login';
import Register from './pages/Register';
import Dashboard from './pages/Dashboard';
import Chat from './pages/Chat';
import Documents from './pages/Documents';
import History from './pages/History';
import Reports from './pages/Reports';
import AdminDashboard from './pages/AdminDashboard';
import Landing from './pages/Landing';
import WorkspaceShell from './components/WorkspaceShell';
import { useAuth } from './context/AuthContext';

function AppRoutes() {
  const { user } = useAuth();
  return (
    <Routes>
      <Route path="/" element={<Landing />} />
      <Route path="/login" element={user ? <Navigate to="/dashboard" /> : <Login />} />
      <Route path="/register" element={user ? <Navigate to="/dashboard" /> : <Register />} />
      <Route path="/dashboard" element={<ProtectedRoute><WorkspaceShell><Dashboard /></WorkspaceShell></ProtectedRoute>} />
      <Route path="/chat" element={<ProtectedRoute><WorkspaceShell><Chat /></WorkspaceShell></ProtectedRoute>} />
      <Route path="/chat/:id" element={<ProtectedRoute><WorkspaceShell><Chat /></WorkspaceShell></ProtectedRoute>} />
      <Route path="/documents" element={<ProtectedRoute><WorkspaceShell><Documents /></WorkspaceShell></ProtectedRoute>} />
      <Route path="/history" element={<ProtectedRoute><WorkspaceShell><History /></WorkspaceShell></ProtectedRoute>} />
      <Route path="/reports" element={<ProtectedRoute><WorkspaceShell><Reports /></WorkspaceShell></ProtectedRoute>} />
      <Route path="/admin" element={<ProtectedRoute adminOnly><WorkspaceShell><AdminDashboard /></WorkspaceShell></ProtectedRoute>} />
      <Route path="*" element={<Navigate to={user ? '/dashboard' : '/'} />} />
    </Routes>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </BrowserRouter>
  );
}
