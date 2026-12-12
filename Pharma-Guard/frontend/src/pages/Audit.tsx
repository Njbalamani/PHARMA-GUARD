import { useEffect, useState } from 'react';
import { auditApi } from '../api/client';
import type { AuditView } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import {
  Badge,
  Button,
  Card,
  EmptyState,
  Field,
  Icon,
  Notice,
  Pagination,
  Spinner,
  errorMessage,
  formatDateTime,
  humanize,
  useToast
} from '../components/ui';

export function AuditPage() {
  const { hasRole } = useAuth();
  const toast = useToast();
  const allowed = hasRole('ADMIN', 'AUDITOR');

  const [items, setItems] = useState<AuditView[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [username, setUsername] = useState('');
  const [action, setAction] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [expanded, setExpanded] = useState<string | null>(null);

  const load = async (targetPage = page) => {
    if (!allowed) return;
    setLoading(true);
    try {
      const result = await auditApi.list({ username, action, page: targetPage, size: 50 });
      setItems(result.content);
      setTotalPages(result.totalPages);
      setTotalElements(result.totalElements);
      setError('');
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (!allowed) return;
    const timer = window.setTimeout(() => void load(), 220);
    return () => window.clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [username, action, page, allowed]);

  const exportCsv = () => {
    const header = ['timestamp', 'username', 'role', 'action', 'entityType', 'entityId', 'httpMethod', 'path', 'ipAddress'];
    const rows = items.map((item) => [
      item.createdAt,
      item.username,
      item.role,
      item.action,
      item.entityType,
      item.entityId ?? '',
      item.httpMethod ?? '',
      item.path ?? '',
      item.ipAddress ?? ''
    ]);
    const csv = [header, ...rows]
      .map((row) => row.map((cell) => `"${String(cell).replace(/"/g, '""')}"`).join(','))
      .join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `pharmaguard-audit-${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    URL.revokeObjectURL(url);
    toast.push('ok', 'Audit page exported to CSV');
  };

  if (!allowed) {
    return (
      <div className="page">
        <Notice tone="warn" title="Restricted area">
          The audit trail is available to Administrator and Auditor roles only.
        </Notice>
      </div>
    );
  }

  return (
    <div className="page">
      <div className="page-hero compact">
        <div>
          <span className="eyebrow">Compliance & traceability</span>
          <h1>Audit Trail</h1>
          <p>Immutable record of security-relevant and data-changing activity across the platform.</p>
        </div>
        <Button variant="secondary" onClick={exportCsv} disabled={!items.length}>
          <Icon name="download" size={16} /> Export CSV
        </Button>
      </div>

      <Card>
        <div className="toolbar toolbar-form">
          <div className="search-box">
            <Icon name="search" size={16} />
            <input placeholder="Filter by username" value={username} onChange={(event) => { setUsername(event.target.value); setPage(0); }} />
          </div>
          <div className="search-box">
            <Icon name="activity" size={16} />
            <input placeholder="Filter by action" value={action} onChange={(event) => { setAction(event.target.value); setPage(0); }} />
          </div>
          <span className="toolbar-count">{totalElements} events</span>
        </div>

        {error ? <Notice tone="danger" title="Unable to load audit trail">{error}</Notice> : null}
        {loading ? <Spinner label="Loading audit events" /> : null}

        {!loading && !error ? (
          <div className="audit-list">
            {items.map((item) => {
              const details = typeof item.details === 'string' ? item.details : item.details ? JSON.stringify(item.details) : '';
              return (
                <div className={`audit-row ${expanded === item.id ? 'expanded' : ''}`} key={item.id}>
                  <button className="audit-main" onClick={() => setExpanded(expanded === item.id ? null : item.id)}>
                    <span className="audit-time mono">{formatDateTime(item.createdAt)}</span>
                    <span className="audit-user">
                      <strong>{item.username}</strong>
                      <Badge tone="info">{humanize(item.role)}</Badge>
                    </span>
                    <span className="audit-action">
                      <strong>{humanize(item.action)}</strong>
                      <span>{humanize(item.entityType)}{item.entityId ? ` · ${item.entityId.slice(0, 8)}` : ''}</span>
                    </span>
                    <span className="audit-http">
                      {item.httpMethod ? <Badge tone="neutral">{item.httpMethod}</Badge> : null}
                      <span className="mono">{item.path ?? '—'}</span>
                    </span>
                    <Icon name="chevron" size={16} />
                  </button>
                  {expanded === item.id ? (
                    <div className="audit-detail">
                      <dl>
                        <div><dt>Entity</dt><dd>{humanize(item.entityType)} · {item.entityId ?? '—'}</dd></div>
                        <div><dt>Request</dt><dd>{item.httpMethod ?? '—'} {item.path ?? '—'}</dd></div>
                        <div><dt>Source IP</dt><dd>{item.ipAddress ?? '—'}</dd></div>
                      </dl>
                      {details ? <pre>{details}</pre> : <p className="muted">No additional detail captured.</p>}
                    </div>
                  ) : null}
                </div>
              );
            })}
            {!items.length ? <EmptyState title="No audit events match this filter" /> : null}
          </div>
        ) : null}

        <Pagination page={page} totalPages={totalPages} totalElements={totalElements} onChange={setPage} />
      </Card>
    </div>
  );
}
