import { useEffect, useState } from 'react';
import { casesApi, drugsApi, reportsApi } from '../api/client';
import type {
  CaseDetail,
  CaseSummary,
  DrugOption,
  PatientSensitiveView,
  ReportView,
  ReporterSensitiveView
} from '../api/types';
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
  SectionHeader,
  Spinner,
  Tabs,
  errorMessage,
  formatDate,
  formatDateTime,
  humanize,
  useToast
} from '../components/ui';

const SERIOUSNESS = ['NON_SERIOUS', 'SERIOUS', 'UNKNOWN'];
const SEVERITY = ['MILD', 'MODERATE', 'SEVERE', 'LIFE_THREATENING', 'UNKNOWN'];
const OUTCOMES = ['RECOVERED', 'RECOVERING', 'NOT_RECOVERED', 'FATAL', 'UNKNOWN'];
const CAUSALITY = ['CERTAIN', 'PROBABLE', 'POSSIBLE', 'UNLIKELY', 'CONDITIONAL', 'UNASSESSABLE'];
const AGE_GROUPS = ['NEONATE', 'PEDIATRIC', 'ADULT', 'ELDERLY', 'UNKNOWN'];
const SEXES = ['MALE', 'FEMALE', 'OTHER', 'UNKNOWN'];
const REPORTER_TYPES = ['PHYSICIAN', 'PHARMACIST', 'NURSE', 'PATIENT', 'CONSUMER', 'OTHER'];
const CASE_STATUSES = ['DRAFT', 'SUBMITTED', 'UNDER_REVIEW', 'NEEDS_INFO', 'APPROVED', 'REJECTED', 'CLOSED'];
const REPORT_TYPES = ['ICSR', 'PSUR', 'DSUR', 'NAP', 'OTHER'];

type DetailTab = 'summary' | 'events' | 'ai' | 'sensitive' | 'reports';

const emptyCaseForm = () => ({
  drugId: '',
  receivedDate: new Date().toISOString().slice(0, 10),
  narrative: '',
  seriousness: 'SERIOUS',
  severity: 'MODERATE',
  outcome: 'RECOVERING',
  caseType: 'Spontaneous',
  assignedTo: '',
  patientAgeGroup: 'ADULT',
  patientSex: 'UNKNOWN',
  patientCountry: '',
  medicalHistory: '',
  concomitantMedications: '',
  reporterName: '',
  reporterType: 'PHYSICIAN',
  reporterOrganization: '',
  reporterEmail: '',
  consentToContact: false
});

const emptyEventForm = () => ({
  eventTerm: '',
  severity: 'MODERATE',
  seriousness: 'SERIOUS',
  onsetDate: '',
  outcome: 'RECOVERING',
  causality: 'POSSIBLE',
  actionTaken: ''
});

export function CasesPage() {
  const { user, hasRole } = useAuth();
  const toast = useToast();
  const canCreate = hasRole('ADMIN', 'PV_SPECIALIST', 'QUALITY_OFFICER');
  const canWorkflow = hasRole('ADMIN', 'PV_SPECIALIST');
  const canSensitive = hasRole('ADMIN', 'PV_SPECIALIST');
  const canAi = hasRole('ADMIN', 'PV_SPECIALIST', 'QUALITY_OFFICER', 'RESEARCHER');

  const [items, setItems] = useState<CaseSummary[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [drugs, setDrugs] = useState<DrugOption[]>([]);
  const [createOpen, setCreateOpen] = useState(false);
  const [caseForm, setCaseForm] = useState(emptyCaseForm());
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState('');

  const [selected, setSelected] = useState<CaseDetail | null>(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [tab, setTab] = useState<DetailTab>('summary');
  const [eventForm, setEventForm] = useState(emptyEventForm());
  const [eventSaving, setEventSaving] = useState(false);
  const [aiLoading, setAiLoading] = useState('');
  const [aiResult, setAiResult] = useState<Record<string, unknown> | null>(null);
  const [patient, setPatient] = useState<PatientSensitiveView | null>(null);
  const [reporter, setReporter] = useState<ReporterSensitiveView | null>(null);
  const [sensitiveLoading, setSensitiveLoading] = useState(false);
  const [reports, setReports] = useState<ReportView[]>([]);
  const [workflowNote, setWorkflowNote] = useState('');
  const [reportFormOpen, setReportFormOpen] = useState(false);
  const [reportForm, setReportForm] = useState({
    reportType: 'ICSR',
    regulatoryAuthority: 'CDSCO (demo)',
    dueDate: '',
    notes: ''
  });
  const [reportSaving, setReportSaving] = useState(false);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setLoading(true);
      casesApi
        .list({ q: query, status, page, size: 20 })
        .then((result) => {
          setItems(result.content);
          setTotalPages(result.totalPages);
          setTotalElements(result.totalElements);
          setError('');
        })
        .catch((err) => setError(errorMessage(err)))
        .finally(() => setLoading(false));
    }, 220);
    return () => window.clearTimeout(timer);
  }, [query, status, page]);

  useEffect(() => {
    drugsApi.options().then(setDrugs).catch(() => setDrugs([]));
  }, []);

  const refreshSelected = async (id: string) => {
    const detail = await casesApi.get(id);
    setSelected(detail);
    return detail;
  };

  const openCase = async (id: string) => {
    setDetailLoading(true);
    setTab('summary');
    setAiResult(null);
    setPatient(null);
    setReporter(null);
    try {
      const [detail, caseReports] = await Promise.all([casesApi.get(id), casesApi.reports(id)]);
      setSelected(detail);
      setReports(caseReports);
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setDetailLoading(false);
    }
  };

  const createCase = async (event: React.FormEvent) => {
    event.preventDefault();
    setSaving(true);
    setFormError('');
    try {
      const created = await casesApi.create({
        drugId: caseForm.drugId,
        receivedDate: caseForm.receivedDate,
        narrative: caseForm.narrative,
        seriousness: caseForm.seriousness,
        severity: caseForm.severity,
        outcome: caseForm.outcome,
        caseType: caseForm.caseType || null,
        assignedTo: caseForm.assignedTo || null,
        patient: {
          ageGroup: caseForm.patientAgeGroup,
          sex: caseForm.patientSex,
          country: caseForm.patientCountry || null,
          medicalHistory: caseForm.medicalHistory || null,
          concomitantMedications: caseForm.concomitantMedications || null
        },
        reporter: {
          name: caseForm.reporterName || 'Anonymous reporter',
          reporterType: caseForm.reporterType,
          organization: caseForm.reporterOrganization || null,
          email: caseForm.reporterEmail || null,
          consentToContact: caseForm.consentToContact
        }
      });
      toast.push('ok', `Case ${created.caseNumber} created`);
      setCreateOpen(false);
      setCaseForm(emptyCaseForm());
      setPage(0);
      await openCase(created.id);
      setLoading(true);
      const refreshed = await casesApi.list({ q: query, status, page: 0, size: 20 });
      setItems(refreshed.content);
      setTotalElements(refreshed.totalElements);
    } catch (err) {
      setFormError(errorMessage(err));
    } finally {
      setSaving(false);
      setLoading(false);
    }
  };

  const workflow = async (label: string, action: () => Promise<CaseDetail>) => {
    if (!selected) return;
    try {
      await action();
      await refreshSelected(selected.id);
      toast.push('ok', label);
      setLoading(true);
      const refreshed = await casesApi.list({ q: query, status, page, size: 20 });
      setItems(refreshed.content);
      setTotalPages(refreshed.totalPages);
      setTotalElements(refreshed.totalElements);
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const addEvent = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!selected) return;
    setEventSaving(true);
    try {
      const updated = await casesApi.addEvent(selected.id, {
        ...eventForm,
        onsetDate: eventForm.onsetDate || null
      });
      setSelected(updated);
      setEventForm(emptyEventForm());
      toast.push('ok', 'Adverse event added');
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setEventSaving(false);
    }
  };

  const runAi = async (kind: 'classify' | 'summarize' | 'prioritize' | 'duplicates') => {
    if (!selected) return;
    setAiLoading(kind);
    setAiResult(null);
    try {
      const fn = kind === 'classify' ? casesApi.classify
        : kind === 'summarize' ? casesApi.summarize
        : kind === 'prioritize' ? casesApi.prioritize
        : casesApi.duplicates;
      const result = await fn(selected.id);
      setAiResult(result);
      await refreshSelected(selected.id);
      toast.push('ok', `AI ${kind} completed — review output before acting`);
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setAiLoading('');
    }
  };

  const loadSensitive = async () => {
    if (!selected) return;
    setSensitiveLoading(true);
    try {
      const [patientData, reporterData] = await Promise.all([
        casesApi.patient(selected.id),
        casesApi.reporter(selected.id)
      ]);
      setPatient(patientData);
      setReporter(reporterData);
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setSensitiveLoading(false);
    }
  };

  const openReports = async () => {
    if (!selected) return;
    setTab('reports');
    try {
      setReports(await casesApi.reports(selected.id));
    } catch {
      setReports([]);
    }
  };

  const createReport = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!selected) return;
    setReportSaving(true);
    try {
      const created = await reportsApi.create(selected.id, {
        reportType: reportForm.reportType,
        regulatoryAuthority: reportForm.regulatoryAuthority,
        dueDate: reportForm.dueDate || null,
        notes: reportForm.notes || null
      });
      toast.push('ok', `Report ${created.reportNumber} drafted`);
      setReports(await casesApi.reports(selected.id));
      setReportFormOpen(false);
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setReportSaving(false);
    }
  };

  const nextActions = (caseDetail: CaseDetail) => {
    if (!canWorkflow) return null;
    if (caseDetail.status === 'DRAFT' || caseDetail.status === 'NEEDS_INFO') {
      return <Button variant="primary" onClick={() => void workflow('Case submitted', () => casesApi.submit(caseDetail.id))}>Submit case</Button>;
    }
    if (caseDetail.status === 'SUBMITTED') {
      return <Button variant="primary" onClick={() => void workflow('Review started', () => casesApi.startReview(caseDetail.id))}>Start review</Button>;
    }
    if (caseDetail.status === 'UNDER_REVIEW') {
      return (
        <>
          <Button variant="primary" onClick={() => void workflow('Case approved', () => casesApi.review(caseDetail.id, 'APPROVED', workflowNote))}>Approve</Button>
          <Button variant="secondary" onClick={() => void workflow('Case marked needs info', () => casesApi.review(caseDetail.id, 'NEEDS_INFO', workflowNote))}>Needs info</Button>
          <Button variant="danger" onClick={() => void workflow('Case rejected', () => casesApi.review(caseDetail.id, 'REJECTED', workflowNote))}>Reject</Button>
        </>
      );
    }
    if (caseDetail.status === 'APPROVED') {
      return <Button variant="primary" onClick={() => void workflow('Case closed', () => casesApi.close(caseDetail.id))}>Close case</Button>;
    }
    return null;
  };

  return (
    <div className="page">
      <div className="page-hero compact">
        <div>
          <span className="eyebrow">Adverse event operations</span>
          <h1>Safety Cases</h1>
          <p>Intake, triage, review and closure of adverse event reports with AI-assisted decision support.</p>
        </div>
        {canCreate ? (
          <Button variant="primary" onClick={() => { setCaseForm(emptyCaseForm()); setFormError(''); setCreateOpen(true); }}>
            <Icon name="plus" size={16} /> New safety case
          </Button>
        ) : null}
      </div>

      <Card>
        <div className="toolbar">
          <div className="search-box">
            <Icon name="search" size={16} />
            <input
              placeholder="Search case number, narrative or product"
              value={query}
              onChange={(event) => { setQuery(event.target.value); setPage(0); }}
            />
          </div>
          <select className="compact-select" value={status} onChange={(event) => { setStatus(event.target.value); setPage(0); }}>
            <option value="">All statuses</option>
            {CASE_STATUSES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
          </select>
          <span className="toolbar-count">{totalElements} cases</span>
        </div>

        {error ? <Notice tone="danger" title="Unable to load cases">{error}</Notice> : null}
        {loading ? <Spinner label="Loading safety cases" /> : null}

        {!loading && !error ? (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Case</th>
                  <th>Product</th>
                  <th>Seriousness</th>
                  <th>Severity</th>
                  <th>Priority</th>
                  <th>Status</th>
                  <th>Received</th>
                  <th>Assigned</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {items.map((item) => (
                  <tr key={item.id} className="clickable" onClick={() => void openCase(item.id)}>
                    <td>
                      <div className="cell-stack">
                        <strong>{item.caseNumber}</strong>
                        <span>{item.aiClassifiedCategory ? `AI: ${item.aiClassifiedCategory}` : 'Unclassified'}</span>
                      </div>
                    </td>
                    <td>{item.drugName}</td>
                    <td><Badge status={item.seriousness} /></td>
                    <td><Badge status={item.severity} /></td>
                    <td>
                      {item.priorityScore != null ? (
                        <span className={`priority ${item.priorityScore >= 70 ? 'high' : item.priorityScore >= 40 ? 'mid' : 'low'}`}>
                          {item.priorityScore.toFixed(0)}
                        </span>
                      ) : '—'}
                    </td>
                    <td><Badge status={item.status} /></td>
                    <td>{formatDate(item.receivedDate)}</td>
                    <td>{item.assignedTo ?? '—'}</td>
                    <td><Icon name="chevron" size={16} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
            {!items.length ? <EmptyState title="No cases match this filter" /> : null}
          </div>
        ) : null}

        <Pagination page={page} totalPages={totalPages} totalElements={totalElements} onChange={setPage} />
      </Card>

      {createOpen ? (
        <Modal
          title="New safety case"
          subtitle="Create a structured ICSR intake record"
          onClose={() => setCreateOpen(false)}
          wide
        >
          <form className="form-stack" onSubmit={createCase}>
            <div className="form-grid">
              <Field label="Suspected product" required>
                <select value={caseForm.drugId} onChange={(event) => setCaseForm({ ...caseForm, drugId: event.target.value })} required>
                  <option value="">Select product</option>
                  {drugs.map((drug) => <option key={drug.id} value={drug.id}>{drug.name} · {drug.drugCode}</option>)}
                </select>
              </Field>
              <Field label="Received date" required>
                <input type="date" value={caseForm.receivedDate} onChange={(event) => setCaseForm({ ...caseForm, receivedDate: event.target.value })} required />
              </Field>
              <Field label="Seriousness" required>
                <select value={caseForm.seriousness} onChange={(event) => setCaseForm({ ...caseForm, seriousness: event.target.value })}>
                  {SERIOUSNESS.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                </select>
              </Field>
              <Field label="Severity" required>
                <select value={caseForm.severity} onChange={(event) => setCaseForm({ ...caseForm, severity: event.target.value })}>
                  {SEVERITY.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                </select>
              </Field>
              <Field label="Outcome" required>
                <select value={caseForm.outcome} onChange={(event) => setCaseForm({ ...caseForm, outcome: event.target.value })}>
                  {OUTCOMES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                </select>
              </Field>
              <Field label="Case type">
                <input value={caseForm.caseType} onChange={(event) => setCaseForm({ ...caseForm, caseType: event.target.value })} />
              </Field>
              <Field label="Assign to">
                <input value={caseForm.assignedTo} onChange={(event) => setCaseForm({ ...caseForm, assignedTo: event.target.value })} placeholder="pv.specialist" />
              </Field>
            </div>
            <Field label="Narrative" hint="Minimum 10 characters. Synthesize the reporter's account without unnecessary identifiers." required>
              <textarea rows={4} value={caseForm.narrative} onChange={(event) => setCaseForm({ ...caseForm, narrative: event.target.value })} required minLength={10} />
            </Field>
            <div className="form-section-title">Patient (pseudonymized)</div>
            <div className="form-grid three">
              <Field label="Age group">
                <select value={caseForm.patientAgeGroup} onChange={(event) => setCaseForm({ ...caseForm, patientAgeGroup: event.target.value })}>
                  {AGE_GROUPS.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                </select>
              </Field>
              <Field label="Sex">
                <select value={caseForm.patientSex} onChange={(event) => setCaseForm({ ...caseForm, patientSex: event.target.value })}>
                  {SEXES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                </select>
              </Field>
              <Field label="Country">
                <input value={caseForm.patientCountry} onChange={(event) => setCaseForm({ ...caseForm, patientCountry: event.target.value })} />
              </Field>
            </div>
            <div className="form-grid">
              <Field label="Medical history">
                <textarea rows={2} value={caseForm.medicalHistory} onChange={(event) => setCaseForm({ ...caseForm, medicalHistory: event.target.value })} />
              </Field>
              <Field label="Concomitant medications">
                <textarea rows={2} value={caseForm.concomitantMedications} onChange={(event) => setCaseForm({ ...caseForm, concomitantMedications: event.target.value })} />
              </Field>
            </div>
            <div className="form-section-title">Reporter</div>
            <div className="form-grid">
              <Field label="Name">
                <input value={caseForm.reporterName} onChange={(event) => setCaseForm({ ...caseForm, reporterName: event.target.value })} />
              </Field>
              <Field label="Reporter type">
                <select value={caseForm.reporterType} onChange={(event) => setCaseForm({ ...caseForm, reporterType: event.target.value })}>
                  {REPORTER_TYPES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                </select>
              </Field>
              <Field label="Organization">
                <input value={caseForm.reporterOrganization} onChange={(event) => setCaseForm({ ...caseForm, reporterOrganization: event.target.value })} />
              </Field>
              <Field label="Email">
                <input type="email" value={caseForm.reporterEmail} onChange={(event) => setCaseForm({ ...caseForm, reporterEmail: event.target.value })} />
              </Field>
            </div>
            {formError ? <Notice tone="danger">{formError}</Notice> : null}
            <div className="modal-actions">
              <Button type="button" variant="ghost" onClick={() => setCreateOpen(false)}>Cancel</Button>
              <Button type="submit" variant="primary" loading={saving}>Create case</Button>
            </div>
          </form>
        </Modal>
      ) : null}

      {selected ? (
        <Modal
          title={selected.caseNumber}
          subtitle={`${selected.drugName} · received ${formatDate(selected.receivedDate)}`}
          onClose={() => setSelected(null)}
          wide
        >
          {detailLoading ? <Spinner /> : null}
          <div className="detail-topline">
            <Badge status={selected.status} />
            <Badge status={selected.seriousness} />
            <Badge status={selected.severity} />
            {selected.priorityScore != null ? <Badge tone="accent">Priority {selected.priorityScore.toFixed(0)}</Badge> : null}
            {selected.aiClassifiedCategory ? <Badge tone="info">AI · {selected.aiClassifiedCategory}</Badge> : null}
            <span>Assigned: {selected.assignedTo ?? 'unassigned'}</span>
          </div>

          <Tabs
            value={tab}
            onChange={(value) => {
              setTab(value);
              if (value === 'sensitive') void loadSensitive();
              if (value === 'reports') void openReports();
            }}
            items={[
              { value: 'summary', label: 'Summary' },
              { value: 'events', label: `Events (${selected.adverseEvents.length})` },
              { value: 'ai', label: 'AI insights' },
              { value: 'sensitive', label: 'Restricted data' },
              { value: 'reports', label: `Reports (${reports.length})` }
            ]}
          />

          {tab === 'summary' ? (
            <div className="detail-stack">
              <div className="detail-grid">
                <div className="detail-card span-2">
                  <h4>Case narrative</h4>
                  <p>{selected.narrative}</p>
                </div>
                <div className="detail-card">
                  <h4>Structured fields</h4>
                  <dl>
                    <div><dt>Outcome</dt><dd>{humanize(selected.outcome)}</dd></div>
                    <div><dt>Case type</dt><dd>{selected.caseType ?? '—'}</dd></div>
                    <div><dt>Follow-ups</dt><dd>{selected.followUpCount}</dd></div>
                    <div><dt>Closed</dt><dd>{formatDate(selected.closedDate)}</dd></div>
                    <div><dt>Updated</dt><dd>{formatDateTime(selected.updatedAt)}</dd></div>
                  </dl>
                </div>
                <div className="detail-card">
                  <h4>Patient & reporter</h4>
                  <dl>
                    <div><dt>Pseudonym</dt><dd>{selected.patient?.pseudonym ?? '—'}</dd></div>
                    <div><dt>Age / sex</dt><dd>{selected.patient ? `${humanize(selected.patient.ageGroup)} / ${humanize(selected.patient.sex)}` : '—'}</dd></div>
                    <div><dt>Reporter</dt><dd>{selected.reporter ? `${selected.reporter.name} (${humanize(selected.reporter.reporterType)})` : '—'}</dd></div>
                    <div><dt>Organization</dt><dd>{selected.reporter?.organization ?? '—'}</dd></div>
                  </dl>
                </div>
              </div>

              <SectionHeader title="Review history" subtitle="Every transition is captured in the audit trail" />
              <div className="timeline">
                {[...selected.reviews].reverse().map((review) => (
                  <div className="timeline-item" key={review.id}>
                    <span className="timeline-dot" />
                    <div>
                      <strong>{humanize(review.decision)} · {review.reviewStage}</strong>
                      <p>{review.comments || 'No comments recorded.'}</p>
                      <span>{review.reviewer} · {formatDateTime(review.createdAt)}</span>
                    </div>
                  </div>
                ))}
                {!selected.reviews.length ? <p className="muted">No review decisions recorded yet.</p> : null}
              </div>
            </div>
          ) : null}

          {tab === 'events' ? (
            <div className="detail-stack">
              <div className="event-list">
                {selected.adverseEvents.map((event) => (
                  <div className="event-card" key={event.id}>
                    <div className="event-head">
                      <strong>{event.eventTerm}</strong>
                      <div>
                        <Badge status={event.severity} />
                        <Badge status={event.seriousness} />
                      </div>
                    </div>
                    <div className="event-meta">
                      <span>Causality: {humanize(event.causality)}</span>
                      <span>Outcome: {humanize(event.outcome)}</span>
                      <span>Onset: {formatDate(event.onsetDate)}</span>
                    </div>
                    {event.actionTaken ? <p>{event.actionTaken}</p> : null}
                  </div>
                ))}
                {!selected.adverseEvents.length ? <EmptyState title="No adverse events recorded" description="Add an event before submitting the case." /> : null}
              </div>

              {canCreate && selected.status !== 'CLOSED' ? (
                <form className="inline-form" onSubmit={addEvent}>
                  <div className="form-section-title">Add adverse event</div>
                  <div className="form-grid three">
                    <Field label="Event term" required>
                      <input value={eventForm.eventTerm} onChange={(event) => setEventForm({ ...eventForm, eventTerm: event.target.value })} required />
                    </Field>
                    <Field label="Severity" required>
                      <select value={eventForm.severity} onChange={(event) => setEventForm({ ...eventForm, severity: event.target.value })}>
                        {SEVERITY.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                      </select>
                    </Field>
                    <Field label="Seriousness" required>
                      <select value={eventForm.seriousness} onChange={(event) => setEventForm({ ...eventForm, seriousness: event.target.value })}>
                        {SERIOUSNESS.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                      </select>
                    </Field>
                    <Field label="Causality" required>
                      <select value={eventForm.causality} onChange={(event) => setEventForm({ ...eventForm, causality: event.target.value })}>
                        {CAUSALITY.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                      </select>
                    </Field>
                    <Field label="Outcome" required>
                      <select value={eventForm.outcome} onChange={(event) => setEventForm({ ...eventForm, outcome: event.target.value })}>
                        {OUTCOMES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                      </select>
                    </Field>
                    <Field label="Onset date">
                      <input type="date" value={eventForm.onsetDate} onChange={(event) => setEventForm({ ...eventForm, onsetDate: event.target.value })} />
                    </Field>
                  </div>
                  <Field label="Action taken">
                    <input value={eventForm.actionTaken} onChange={(event) => setEventForm({ ...eventForm, actionTaken: event.target.value })} />
                  </Field>
                  <Button type="submit" variant="secondary" loading={eventSaving}>Add event</Button>
                </form>
              ) : null}
            </div>
          ) : null}

          {tab === 'ai' ? (
            <div className="detail-stack">
              <Notice tone="warn" title="Advisory AI only">
                Outputs are generated by transparent statistical/ML models and must be reviewed by a qualified PV specialist.
                Never use these outputs as the sole basis for regulatory or clinical decisions.
              </Notice>
              <div className="ai-actions">
                <Button variant="secondary" loading={aiLoading === 'classify'} disabled={!canAi} onClick={() => void runAi('classify')}>
                  <Icon name="sparkles" size={15} /> Classify reaction
                </Button>
                <Button variant="secondary" loading={aiLoading === 'summarize'} disabled={!canAi} onClick={() => void runAi('summarize')}>
                  <Icon name="file" size={15} /> Summarize narrative
                </Button>
                <Button variant="secondary" loading={aiLoading === 'prioritize'} disabled={!canAi} onClick={() => void runAi('prioritize')}>
                  <Icon name="activity" size={15} /> Score priority
                </Button>
                <Button variant="secondary" loading={aiLoading === 'duplicates'} disabled={!canAi} onClick={() => void runAi('duplicates')}>
                  <Icon name="search" size={15} /> Duplicate screen
                </Button>
              </div>
              {!canAi ? <Notice tone="info">Your role has read-only access to AI outputs.</Notice> : null}

              <div className="detail-grid">
                <div className="detail-card">
                  <h4>Persisted AI analysis</h4>
                  <dl>
                    <div><dt>Category</dt><dd>{selected.aiClassifiedCategory ?? 'Not classified'}</dd></div>
                    <div><dt>Priority</dt><dd>{selected.priorityScore ?? 'Not scored'}</dd></div>
                    <div><dt>Model</dt><dd>{selected.aiModelVersion ?? '—'}</dd></div>
                  </dl>
                </div>
                <div className="detail-card">
                  <h4>Saved summary</h4>
                  <p>{selected.aiSummary ?? 'No summary saved for this case yet.'}</p>
                </div>
              </div>

              {aiResult ? (
                <div className="ai-result">
                  <SectionHeader title="Latest AI response" subtitle="Raw model response for auditability" />
                  <pre>{JSON.stringify(aiResult, null, 2)}</pre>
                </div>
              ) : null}
            </div>
          ) : null}

          {tab === 'sensitive' ? (
            <div className="detail-stack">
              {!canSensitive ? (
                <Notice tone="danger" title="Access restricted">
                  Sensitive patient and reporter identifiers are limited to administrators and PV specialists.
                </Notice>
              ) : sensitiveLoading ? <Spinner label="Decrypting sensitive fields" /> : (
                <>
                  <Notice tone="warn" title="Sensitive data access">
                    Identifiers are encrypted at rest with AES-GCM. Access to these fields is auditable.
                  </Notice>
                  <div className="detail-grid">
                    <div className="detail-card">
                      <h4>Patient record</h4>
                      <dl>
                        <div><dt>Pseudonym</dt><dd>{patient?.pseudonym ?? selected.patient?.pseudonym ?? '—'}</dd></div>
                        <div><dt>Age group</dt><dd>{humanize(patient?.ageGroup)}</dd></div>
                        <div><dt>Sex</dt><dd>{humanize(patient?.sex)}</dd></div>
                        <div><dt>Country</dt><dd>{patient?.country ?? '—'}</dd></div>
                        <div><dt>Medical history</dt><dd>{patient?.medicalHistory ?? '—'}</dd></div>
                        <div><dt>Concomitant medications</dt><dd>{patient?.concomitantMedications ?? '—'}</dd></div>
                      </dl>
                    </div>
                    <div className="detail-card">
                      <h4>Reporter record</h4>
                      <dl>
                        <div><dt>Name</dt><dd>{reporter?.name ?? selected.reporter?.name ?? '—'}</dd></div>
                        <div><dt>Type</dt><dd>{humanize(reporter?.reporterType)}</dd></div>
                        <div><dt>Organization</dt><dd>{reporter?.organization ?? '—'}</dd></div>
                        <div><dt>Email</dt><dd>{reporter?.email ?? '—'}</dd></div>
                        <div><dt>Phone</dt><dd>{reporter?.phone ?? '—'}</dd></div>
                        <div><dt>Consent to contact</dt><dd>{reporter?.consentToContact ? 'Yes' : 'No'}</dd></div>
                      </dl>
                    </div>
                  </div>
                </>
              )}
            </div>
          ) : null}

          {tab === 'reports' ? (
            <div className="detail-stack">
              <SectionHeader
                title="Regulatory reports"
                subtitle="Drafts generated from this case"
                actions={canWorkflow ? (
                  <Button variant="primary" size="sm" onClick={() => setReportFormOpen(true)}>
                    <Icon name="plus" size={15} /> Draft report
                  </Button>
                ) : undefined}
              />
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr><th>Report</th><th>Type</th><th>Authority</th><th>Due</th><th>Status</th><th>Version</th></tr>
                  </thead>
                  <tbody>
                    {reports.map((report) => (
                      <tr key={report.id}>
                        <td className="mono">{report.reportNumber}</td>
                        <td>{report.reportType}</td>
                        <td>{report.regulatoryAuthority}</td>
                        <td>{formatDate(report.dueDate)}</td>
                        <td><Badge status={report.status} /></td>
                        <td>v{report.version}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
                {!reports.length ? <EmptyState title="No reports drafted" description="Draft a report once the case has at least one adverse event." /> : null}
              </div>
            </div>
          ) : null}

          <div className="modal-actions split">
            <div className="workflow-actions">
              {nextActions(selected)}
              {selected.status === 'CLOSED' && canWorkflow ? (
                <Button
                  variant="secondary"
                  onClick={() => void workflow('Follow-up recorded', () => casesApi.followUp(selected.id, workflowNote || 'Follow-up received'))}
                >
                  Record follow-up
                </Button>
              ) : null}
            </div>
            <div className="workflow-note">
              {canWorkflow ? (
                <input
                  value={workflowNote}
                  onChange={(event) => setWorkflowNote(event.target.value)}
                  placeholder="Review / follow-up note"
                />
              ) : null}
              <Button variant="ghost" onClick={() => setSelected(null)}>Close</Button>
            </div>
          </div>
        </Modal>
      ) : null}

      {reportFormOpen && selected ? (
        <Modal
          title={`Draft report for ${selected.caseNumber}`}
          subtitle="Generate a regulatory draft from the structured case"
          onClose={() => setReportFormOpen(false)}
        >
          <form className="form-stack" onSubmit={createReport}>
            <Field label="Report type" required>
              <select value={reportForm.reportType} onChange={(event) => setReportForm({ ...reportForm, reportType: event.target.value })}>
                {REPORT_TYPES.map((item) => <option key={item} value={item}>{item}</option>)}
              </select>
            </Field>
            <Field label="Regulatory authority" required>
              <input value={reportForm.regulatoryAuthority} onChange={(event) => setReportForm({ ...reportForm, regulatoryAuthority: event.target.value })} required />
            </Field>
            <Field label="Due date">
              <input type="date" value={reportForm.dueDate} onChange={(event) => setReportForm({ ...reportForm, dueDate: event.target.value })} />
            </Field>
            <Field label="Notes">
              <textarea rows={3} value={reportForm.notes} onChange={(event) => setReportForm({ ...reportForm, notes: event.target.value })} />
            </Field>
            <div className="modal-actions">
              <Button type="button" variant="ghost" onClick={() => setReportFormOpen(false)}>Cancel</Button>
              <Button type="submit" variant="primary" loading={reportSaving}>Draft report</Button>
            </div>
          </form>
        </Modal>
      ) : null}
    </div>
  );
}
