import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { useAuth } from './auth/AuthContext';
import { Layout } from './components/Layout';
import { Button, Icon, Spinner } from './components/ui';
import { LoginPage } from './pages/Login';
import { DashboardPage } from './pages/Dashboard';
import { DrugsPage } from './pages/Drugs';
import { CasesPage } from './pages/Cases';
import { SignalsPage } from './pages/Signals';
import { BatchesPage } from './pages/Batches';
import { InteractionsPage } from './pages/Interactions';
import { ReportsPage } from './pages/Reports';
import { AuditPage } from './pages/Audit';
import { ProfilePage } from './pages/Profile';

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="login-shell" style={{ gridTemplateColumns: '1fr', placeItems: 'center' }}>
        <Spinner label="Restoring secure session" />
      </div>
    );
  }

  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }

  return <>{children}</>;
}

function NotFoundPage() {
  return (
    <div className="page">
      <div className="empty-state" style={{ paddingTop: 90 }}>
        <div className="empty-icon">
          <Icon name="warning" size={22} />
        </div>
        <h4>Page not found</h4>
        <p>The requested view does not exist or you may not have access to it.</p>
        <Button variant="primary" onClick={() => window.history.back()}>
          Go back
        </Button>
      </div>
    </div>
  );
}

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        path="/"
        element={
          <ProtectedRoute>
            <Layout />
          </ProtectedRoute>
        }
      >
        <Route index element={<DashboardPage />} />
        <Route path="drugs" element={<DrugsPage />} />
        <Route path="cases" element={<CasesPage />} />
        <Route path="signals" element={<SignalsPage />} />
        <Route path="batches" element={<BatchesPage />} />
        <Route path="interactions" element={<InteractionsPage />} />
        <Route path="reports" element={<ReportsPage />} />
        <Route path="audit" element={<AuditPage />} />
        <Route path="profile" element={<ProfilePage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  );
}
