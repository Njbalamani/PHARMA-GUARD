import { useEffect, useState } from 'react';
import { casesApi, reportsApi } from '../api/client';
import type { CaseSummary, ReportView } from '../api/types';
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
  Pagination,
  Spinner,
  errorMessage,
  formatDate,
  formatDateTime,
  humanize,
  useToast
} from '../components/ui';

const REPORT_TYPES = ['ICSR', 'PSUR', 'DSUR', 'NAP', 'OTHER'];
const REPORT_STATUSES = ['DRAFT', 'UNDER_REVIEW', 'APPROVED', 'SUBMITTED', 'ACKNOWLEDGED'];

const NEXT_STATUS: Record<string, string | null> = {
  DRAFT: 'UNDER_REVIEW',
  UNDER_REVIEW: 'APPROVED',
  APPROVED: 'SUBMITTED',
  SUBMITTED: 'ACKNOWLEDGED',
  ACKNOWLEDGED: null
};

export function ReportsPage() {
  const { hasRole } = useAuth();
  const toast = useToast();
  const canManage = hasRole('ADMIN', 'PV_SPECIALIST');

  const [items, setItems] = useState<ReportView[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [cases, setCases] = useState<CaseSummary[]>([]);
  const [createOpen, setCreateOpen] = useState(false);
  const [createForm, setCreateForm] = useState({
    caseId: '',
    reportType: 'ICSR',
    regulatoryAuthority: '',
    dueDate: '',
    notes: ''
  });
  const [creating, setCreating] = useState(false);
  const [createError, setCreateError] = useState('');

  const [selected, setSelected] = useState<ReportView | null>(null);
  const [transitionNotes, setTransitionNotes] = useState('');
  const [transitioning, setTransitioning] = useState(false);

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const result = await reportsApi.list({ q: query, status, page: targetPage, size: 20 });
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
    const timer = window.setTimeout(() => void load(), 220);
    return () => window.clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [query, status, page]);

  useEffect(() => {
    casesApi.list({ size: 100 }).then((result) => setCases(result.content)).catch(() => setCases([]));
  }, []);

  const openCreate = () => {
    setCreateError('');
    setCreateForm({ caseId: '', reportType: 'ICSR', regulatoryAuthority: '', dueDate: '', notes: '' });
    setCreateOpen(true);
  };

  const createReport = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!createForm.caseId) return;
    setCreating(true);
    setCreateError('');
    try {
      const created = await reportsApi.create(createForm.caseId, {
        reportType: createForm.reportType,
        regulatoryAuthority: createForm.regulatoryAuthority,
        dueDate: createForm.dueDate || null,
        notes: createForm.notes || null
      });
      toast.push('ok', `Report ${created.reportNumber} created`);
      setCreateOpen(false);
      setPage(0);
      await load(0);
      setSelected(created);
    } catch (err) {
      setCreateError(errorMessage(err));
    } finally {
      setCreating(false);
    }
  };

  const transition = async (report: ReportView, nextStatus: string) => {
    setTransitioning(true);
    try {
      const updated = await reportsApi.updateStatus(report.id, nextStatus, transitionNotes || undefined);
      setSelected(updated);
      setItems((current) => current.map((item) => (item.id === updated.id ? updated : item)));
      setTransitionNotes('');
      toast.push('ok', `Report moved to ${humanize(nextStatus)}`);
      await load();
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setTransitioning(false);
    }
  };

  const overdue = (report: ReportView) =>
    report.dueDate && !report.submittedAt && new Date(report.dueDate) < new Date() && report.status !== 'ACKNOWLEDGED';

  return (
    <div className="page">
      <div className="page-hero compact">
        <div>
          <span className="eyebrow">Regulatory submissions</span>
          <h1>Safety Reports</h1>
          <p>Track ICSR, PSUR and DSUR submissions through approval and acknowledgement.</p>
        </div>
        {canManage ? (
          <Button variant="primary" onClick={openCreate}>
            <Icon name="plus" size={16} /> New report
          </Button>
        ) : null}
      </div>

      <Notice tone="info" title="Workflow">
        Reports move through DRAFT → UNDER REVIEW → APPROVED → SUBMITTED → ACKNOWLEDGED. A new content version is
        recorded on each status change.
      </Notice>

      <Card>
        <div className="toolbar">
          <div className="search-box">
            <Icon name="search" size={16} />
            <input placeholder="Search report number, case or authority" value={query} onChange={(event) => { setQuery(event.target.value); setPage(0); }} />
          </div>
          <select className="compact-select" value={status} onChange={(event) => { setStatus(event.target.value); setPage(0); }}>
            <option value="">All statuses</option>
            {REPORT_STATUSES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
          </select>
          <span className="toolbar-count">{totalElements} reports</span>
        </div>

        {error ? <Notice tone="danger" title="Unable to load reports">{error}</Notice> : null}
        {loading ? <Spinner label="Loading reports" /> : null}

        {!loading && !error ? (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Report</th>
                  <th>Case</th>
                  <th>Type</th>
                  <th>Authority</th>
                  <th>Due</th>
                  <th>Status</th>
                  <th>Version</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {items.map((report) => (
                  <tr key={report.id} className="clickable" onClick={() => { setSelected(report); setTransitionNotes(''); }}>
                    <td className="mono">{report.reportNumber}</td>
                    <td className="mono">{report.caseNumber}</td>
                    <td>{humanize(report.reportType)}</td>
                    <td>{report.regulatoryAuthority}</td>
                    <td>
                      <span className={overdue(report) ? 'text-danger' : ''}>{formatDate(report.dueDate)}</span>
                      {overdue(report) ? <Badge tone="danger">Overdue</Badge> : null}
                    </td>
                    <td><Badge status={report.status} /></td>
                    <td>v{report.version}</td>
                    <td><Icon name="chevron" size={16} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
            {!items.length ? <EmptyState title="No reports match this filter" /> : null}
          </div>
        ) : null}

        <Pagination page={page} totalPages={totalPages} totalElements={totalElements} onChange={setPage} />
      </Card>

      {createOpen ? (
        <Modal title="Create safety report" subtitle="Linked to an existing safety case" onClose={() => setCreateOpen(false)}>
          <form className="form-stack" onSubmit={createReport}>
            <Field label="Safety case" required>
              <select value={createForm.caseId} onChange={(event) => setCreateForm({ ...createForm, caseId: event.target.value })} required>
                <option value="">Select case</option>
                {cases.map((item) => <option key={item.id} value={item.id}>{item.caseNumber} · {item.drugName}</option>)}
              </select>
            </Field>
            <div className="form-grid">
              <Field label="Report type" required>
                <select value={createForm.reportType} onChange={(event) => setCreateForm({ ...createForm, reportType: event.target.value })}>
                  {REPORT_TYPES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                </select>
              </Field>
              <Field label="Regulatory authority" required>
                <input value={createForm.regulatoryAuthority} onChange={(event) => setCreateForm({ ...createForm, regulatoryAuthority: event.target.value })} placeholder="e.g. FDA, EMA" required />
              </Field>
              <Field label="Due date">
                <input type="date" value={createForm.dueDate} onChange={(event) => setCreateForm({ ...createForm, dueDate: event.target.value })} />
              </Field>
            </div>
            <Field label="Notes">
              <textarea rows={3} value={createForm.notes} onChange={(event) => setCreateForm({ ...createForm, notes: event.target.value })} />
            </Field>
            {createError ? <Notice tone="danger">{createError}</Notice> : null}
            <div className="modal-actions">
              <Button type="button" variant="ghost" onClick={() => setCreateOpen(false)}>Cancel</Button>
              <Button type="submit" variant="primary" loading={creating}>Create report</Button>
            </div>
          </form>
        </Modal>
      ) : null}

      {selected ? (
        <Modal
          title={`Report ${selected.reportNumber}`}
          subtitle={`${selected.caseNumber} · ${humanize(selected.reportType)} · ${selected.regulatoryAuthority}`}
          onClose={() => setSelected(null)}
        >
          <div className="detail-stack">
            <div className="detail-topline">
              <Badge status={selected.status} />
              <span>Version {selected.version}</span>
              {overdue(selected) ? <Badge tone="danger">Overdue</Badge> : null}
            </div>
            <div className="detail-card">
              <dl>
                <div><dt>Due date</dt><dd>{formatDate(selected.dueDate)}</dd></div>
                <div><dt>Submitted</dt><dd>{formatDate(selected.submittedAt)}</dd></div>
                <div><dt>Approved by</dt><dd>{selected.approvedBy ?? '—'}</dd></div>
                <div><dt>Created</dt><dd>{formatDateTime(selected.createdAt)}</dd></div>
                <div><dt>Updated</dt><dd>{formatDateTime(selected.updatedAt)}</dd></div>
              </dl>
            </div>
            {selected.contentSummary ? (
              <Notice tone="info" title="Content summary">{selected.contentSummary}</Notice>
            ) : null}
            {selected.notes ? <p className="muted">{selected.notes}</p> : null}

            <div className="status-track">
              {REPORT_STATUSES.map((step) => {
                const order = REPORT_STATUSES.indexOf(step);
                const current = REPORT_STATUSES.indexOf(selected.status);
                return (
                  <div className={`status-step ${order < current ? 'done' : order === current ? 'active' : ''}`} key={step}>
                    <span className="status-dot" />
                    <span>{humanize(step)}</span>
                  </div>
                );
              })}
            </div>

            {canManage && NEXT_STATUS[selected.status] ? (
              <div className="inline-form">
                <div className="form-section-title">Advance to {humanize(NEXT_STATUS[selected.status] ?? '')}</div>
                <Field label="Transition notes">
                  <textarea rows={2} value={transitionNotes} onChange={(event) => setTransitionNotes(event.target.value)} />
                </Field>
                <Button
                  variant="primary"
                  loading={transitioning}
                  onClick={() => void transition(selected, NEXT_STATUS[selected.status] as string)}
                >
                  <Icon name="arrow" size={16} /> Mark as {humanize(NEXT_STATUS[selected.status] ?? '')}
                </Button>
              </div>
            ) : !canManage ? (
              <Notice tone="info">Read-only: report workflow actions require PV Specialist or Administrator role.</Notice>
            ) : (
              <Notice tone="ok">This report has reached its final status.</Notice>
            )}

            <div className="modal-actions">
              <Button variant="ghost" onClick={() => setSelected(null)}>Close</Button>
            </div>
          </div>
        </Modal>
      ) : null}
    </div>
  );
}
