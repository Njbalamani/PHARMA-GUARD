import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { Button, Field, Icon, errorMessage } from '../components/ui';

const DEMO_ACCOUNTS = [
  { username: 'pv.specialist', label: 'PV Specialist', detail: 'Case workflow + AI review' },
  { username: 'quality.officer', label: 'Quality Officer', detail: 'Batches, inspections, recalls' },
  { username: 'admin', label: 'Administrator', detail: 'Full platform access' },
  { username: 'researcher', label: 'Researcher', detail: 'Read + analytics + AI' },
  { username: 'auditor', label: 'Auditor', detail: 'Read-only + audit trail' }
];

export function LoginPage() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const [username, setUsername] = useState('pv.specialist');
  const [password, setPassword] = useState('PharmaGuard#2026');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  if (user) return <Navigate to="/" replace />;

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setLoading(true);
    setError('');
    try {
      await login(username.trim(), password);
      navigate('/', { replace: true });
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="login-shell">
      <section className="login-visual">
        <div className="login-glow" />
        <div className="login-brand">
          <span className="brand-mark large">
            <Icon name="shield" size={30} />
          </span>
          <div>
            <h1>PharmaGuard AI</h1>
            <p>Pharmacovigilance safety intelligence platform</p>
          </div>
        </div>

        <div className="login-headline">
          <span className="eyebrow">Enterprise safety operations</span>
          <h2>
            Detect risk sooner.
            <br />
            Protect patients with confidence.
          </h2>
          <p>
            Unified adverse event management, statistical signal detection, batch traceability and
            transparent AI decision support — built for regulated pharmacovigilance teams.
          </p>
        </div>

        <div className="login-metrics">
          <div>
            <strong>6</strong>
            <span>Core safety modules</span>
          </div>
          <div>
            <strong>PRR</strong>
            <span>Disproportionality engine</span>
          </div>
          <div>
            <strong>RBAC</strong>
            <span>Role-segregated access</span>
          </div>
        </div>

        <div className="login-features">
          <span><Icon name="check" size={15} /> AES-GCM sensitive-field encryption</span>
          <span><Icon name="check" size={15} /> Immutable audit logging</span>
          <span><Icon name="check" size={15} /> Explainable ML endpoints</span>
          <span><Icon name="check" size={15} /> Full batch-to-recall lineage</span>
        </div>

        <div className="login-warning">
          <Icon name="warning" size={16} />
          Demonstration platform with synthetic data. Not validated for clinical or regulatory decisions.
        </div>
      </section>

      <section className="login-panel">
        <div className="login-card">
          <div className="login-card-head">
            <span className="eyebrow">Secure sign in</span>
            <h2>Welcome back</h2>
            <p>Use a demonstration account to explore the platform.</p>
          </div>

          <form onSubmit={submit}>
            <Field label="Username" required>
              <input
                autoFocus
                value={username}
                onChange={(event) => setUsername(event.target.value)}
                autoComplete="username"
                placeholder="pv.specialist"
              />
            </Field>
            <Field label="Password" required>
              <input
                type="password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                autoComplete="current-password"
                placeholder="••••••••••••"
              />
            </Field>
            {error ? (
              <div className="form-error">
                <Icon name="warning" size={15} />
                {error}
              </div>
            ) : null}
            <Button type="submit" variant="primary" loading={loading} className="full-width">
              Sign in to PharmaGuard
              <Icon name="arrow" size={16} />
            </Button>
          </form>

          <div className="demo-accounts">
            <span className="demo-title">Demo personas · password PharmaGuard#2026</span>
            <div className="demo-grid">
              {DEMO_ACCOUNTS.map((account) => (
                <button
                  key={account.username}
                  type="button"
                  className={`demo-account ${username === account.username ? 'active' : ''}`}
                  onClick={() => {
                    setUsername(account.username);
                    setPassword('PharmaGuard#2026');
                  }}
                >
                  <strong>{account.label}</strong>
                  <span>{account.detail}</span>
                </button>
              ))}
            </div>
          </div>

          <p className="login-footnote">
            Protected by JWT authentication, login rate limiting and role-based authorization.
          </p>
        </div>
      </section>
    </div>
  );
}
