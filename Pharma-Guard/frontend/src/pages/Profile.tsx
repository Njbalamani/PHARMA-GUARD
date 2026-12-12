import { useEffect, useState } from 'react';
import { authApi } from '../api/client';
import type { Role, User } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import {
  Badge,
  Button,
  Card,
  EmptyState,
  Field,
  Icon,
  Modal,
  Notice,
  SectionHeader,
  Spinner,
  StatCard,
  errorMessage,
  formatDate,
  humanize,
  useToast
} from '../components/ui';

const ROLES: Role[] = ['ADMIN', 'PV_SPECIALIST', 'QUALITY_OFFICER', 'RESEARCHER', 'AUDITOR'];

const CAPABILITIES: { role: Role; label: string; description: string }[] = [
  { role: 'ADMIN', label: 'Administrator', description: 'Full platform access, user management, every workflow and configuration.' },
  { role: 'PV_SPECIALIST', label: 'PV Specialist', description: 'Safety cases, assessments, signals, reports, interactions and batch registration.' },
  { role: 'QUALITY_OFFICER', label: 'Quality Officer', description: 'Batch movements, inspections, recalls and quality-driven status changes.' },
  { role: 'RESEARCHER', label: 'Researcher', description: 'Product catalog, signal analysis and read-only access to safety data.' },
  { role: 'AUDITOR', label: 'Auditor', description: 'Read-only oversight with full audit trail and compliance visibility.' }
];

export function ProfilePage() {
  const { user, logout, hasRole } = useAuth();
  const toast = useToast();
  const isAdmin = hasRole('ADMIN');

  const [users, setUsers] = useState<User[]>([]);
  const [usersLoading, setUsersLoading] = useState(false);
  const [usersError, setUsersError] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [createForm, setCreateForm] = useState({
    username: '',
    password: '',
    fullName: '',
    email: '',
    role: 'PV_SPECIALIST' as Role
  });
  const [creating, setCreating] = useState(false);
  const [createError, setCreateError] = useState('');

  const loadUsers = async () => {
    if (!isAdmin) return;
    setUsersLoading(true);
    try {
      setUsers(await authApi.users());
      setUsersError('');
    } catch (err) {
      setUsersError(errorMessage(err));
    } finally {
      setUsersLoading(false);
    }
  };

  useEffect(() => {
    void loadUsers();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [isAdmin]);

  const createUser = async (event: React.FormEvent) => {
    event.preventDefault();
    setCreating(true);
    setCreateError('');
    try {
      const created = await authApi.createUser(createForm);
      setUsers((current) => [...current, created]);
      toast.push('ok', `User ${created.username} created`);
      setCreateOpen(false);
      setCreateForm({ username: '', password: '', fullName: '', email: '', role: 'PV_SPECIALIST' });
    } catch (err) {
      setCreateError(errorMessage(err));
    } finally {
      setCreating(false);
    }
  };

  if (!user) return null;

  return (
    <div className="page">
      <div className="page-hero compact">
        <div>
          <span className="eyebrow">Account & access</span>
          <h1>Profile</h1>
          <p>Your identity, role capabilities and platform session.</p>
        </div>
        <Button variant="secondary" onClick={() => { logout(); toast.push('info', 'Signed out'); }}>
          <Icon name="logout" size={16} /> Sign out
        </Button>
      </div>

      <div className="stat-grid">
        <StatCard label="Signed in as" value={user.fullName} hint={`@${user.username}`} icon="user" tone="teal" />
        <StatCard label="Role" value={humanize(user.role)} hint="Role-based access control" icon="shield" tone="gold" />
        <StatCard label="Account status" value={user.enabled ? 'Active' : 'Disabled'} hint={`Member since ${formatDate(user.createdAt)}`} icon="check" tone="violet" />
      </div>

      <div className="split-grid">
        <Card>
          <SectionHeader title="Account details" subtitle="Managed by your platform administrator" />
          <div className="detail-card">
            <dl>
              <div><dt>Full name</dt><dd>{user.fullName}</dd></div>
              <div><dt>Username</dt><dd className="mono">{user.username}</dd></div>
              <div><dt>Email</dt><dd>{user.email}</dd></div>
              <div><dt>Role</dt><dd><Badge tone="info">{humanize(user.role)}</Badge></dd></div>
              <div><dt>User ID</dt><dd className="mono">{user.id}</dd></div>
            </dl>
          </div>
          <Notice tone="info" title="Session">
            Authentication uses signed, time-limited tokens. Signing out clears the token from this browser.
          </Notice>
        </Card>

        <Card>
          <SectionHeader title="Role capability matrix" subtitle="What each role can do" />
          <div className="capability-list">
            {CAPABILITIES.map((capability) => (
              <div className={`capability-row ${capability.role === user.role ? 'current' : ''}`} key={capability.role}>
                <div>
                  <strong>{capability.label}</strong>
                  <p>{capability.description}</p>
                </div>
                {capability.role === user.role ? <Badge tone="ok">Your role</Badge> : <Badge tone="neutral">{humanize(capability.role)}</Badge>}
              </div>
            ))}
          </div>
        </Card>
      </div>

      {isAdmin ? (
        <Card>
          <SectionHeader
            title="User directory"
            subtitle="Provision accounts and assign roles"
            actions={<Button variant="primary" size="sm" onClick={() => { setCreateError(''); setCreateOpen(true); }}><Icon name="plus" size={16} /> New user</Button>}
          />
          {usersError ? <Notice tone="danger">{usersError}</Notice> : null}
          {usersLoading ? <Spinner label="Loading users" /> : null}
          {!usersLoading && !usersError ? (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr><th>User</th><th>Username</th><th>Email</th><th>Role</th><th>Status</th><th>Created</th></tr>
                </thead>
                <tbody>
                  {users.map((item) => (
                    <tr key={item.id}>
                      <td>{item.fullName}</td>
                      <td className="mono">{item.username}</td>
                      <td>{item.email}</td>
                      <td><Badge tone="info">{humanize(item.role)}</Badge></td>
                      <td><Badge tone={item.enabled ? 'ok' : 'danger'}>{item.enabled ? 'Enabled' : 'Disabled'}</Badge></td>
                      <td>{formatDate(item.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {!users.length ? <EmptyState title="No users found" /> : null}
            </div>
          ) : null}
        </Card>
      ) : null}

      {createOpen ? (
        <Modal title="Create user" subtitle="Provision a new platform account" onClose={() => setCreateOpen(false)}>
          <form className="form-stack" onSubmit={createUser}>
            <div className="form-grid">
              <Field label="Full name" required>
                <input value={createForm.fullName} onChange={(event) => setCreateForm({ ...createForm, fullName: event.target.value })} required />
              </Field>
              <Field label="Username" required>
                <input value={createForm.username} onChange={(event) => setCreateForm({ ...createForm, username: event.target.value })} required />
              </Field>
              <Field label="Email" required>
                <input type="email" value={createForm.email} onChange={(event) => setCreateForm({ ...createForm, email: event.target.value })} required />
              </Field>
              <Field label="Temporary password" required hint="Minimum 12 characters">
                <input type="password" value={createForm.password} onChange={(event) => setCreateForm({ ...createForm, password: event.target.value })} minLength={12} required />
              </Field>
              <Field label="Role" required>
                <select value={createForm.role} onChange={(event) => setCreateForm({ ...createForm, role: event.target.value as Role })}>
                  {ROLES.map((role) => <option key={role} value={role}>{humanize(role)}</option>)}
                </select>
              </Field>
            </div>
            {createError ? <Notice tone="danger">{createError}</Notice> : null}
            <div className="modal-actions">
              <Button type="button" variant="ghost" onClick={() => setCreateOpen(false)}>Cancel</Button>
              <Button type="submit" variant="primary" loading={creating}>Create user</Button>
            </div>
          </form>
        </Modal>
      ) : null}
    </div>
  );
}
