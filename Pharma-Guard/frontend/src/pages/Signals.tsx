import { useEffect, useState } from 'react';
import { drugsApi, signalsApi } from '../api/client';
import type { DrugOption, SignalView } from '../api/types';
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
  errorMessage,
  formatDate,
  humanize,
  useToast
} from '../components/ui';

const SIGNAL_STATUSES = ['NEW', 'UNDER_REVIEW', 'CONFIRMED', 'REFUTED', 'CLOSED'];

export function SignalsPage() {
  const { hasRole } = useAuth();
  const toast = useToast();
  const canReview = hasRole('ADMIN', 'PV_SPECIALIST');
  const canAnalyze = hasRole('ADMIN', 'PV_SPECIALIST', 'RESEARCHER');

  const [items, setItems] = useState<SignalView[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [drugs, setDrugs] = useState<DrugOption[]>([]);
  const [analyzeOpen, setAnalyzeOpen] = useState(false);
  const [analyzeForm, setAnalyzeForm] = useState({
    drugId: '',
    drugTotalCases: 40,
    eventTerm: '',
    eventCount: 8,
    backgroundTerm: '',
    backgroundCount: 6,
    totalBackgroundCases: 300,
    minCases: 3,
    persist: true
  });
  const [analyzing, setAnalyzing] = useState(false);
  const [analyzeError, setAnalyzeError] = useState('');
  const [analyzeResult, setAnalyzeResult] = useState<Record<string, unknown> | null>(null);

  const [selected, setSelected] = useState<SignalView | null>(null);
  const [reviewStatus, setReviewStatus] = useState('UNDER_REVIEW');
  const [reviewNotes, setReviewNotes] = useState('');
  const [reviewSaving, setReviewSaving] = useState(false);

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const result = await signalsApi.list({ q: query, status, page: targetPage, size: 20 });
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
    drugsApi.options().then(setDrugs).catch(() => setDrugs([]));
  }, []);

  const openAnalyze = () => {
    setAnalyzeError('');
    setAnalyzeResult(null);
    setAnalyzeOpen(true);
  };

  const runAnalysis = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!analyzeForm.drugId) return;
    setAnalyzing(true);
    setAnalyzeError('');
    setAnalyzeResult(null);
    try {
      const result = await signalsApi.analyze({
        drugId: analyzeForm.drugId,
        drugTotalCases: analyzeForm.drugTotalCases,
        events: [{ term: analyzeForm.eventTerm, count: analyzeForm.eventCount }],
        backgroundEvents: [{ term: analyzeForm.backgroundTerm || analyzeForm.eventTerm, count: analyzeForm.backgroundCount }],
        totalBackgroundCases: analyzeForm.totalBackgroundCases,
        minCases: analyzeForm.minCases,
        persist: analyzeForm.persist
      });
      setAnalyzeResult(result);
      toast.push('ok', 'Signal analysis completed');
      await load(0);
      setPage(0);
    } catch (err) {
      setAnalyzeError(errorMessage(err));
    } finally {
      setAnalyzing(false);
    }
  };

  const openReview = (signal: SignalView) => {
    setSelected(signal);
    setReviewStatus(signal.status === 'NEW' ? 'UNDER_REVIEW' : signal.status);
    setReviewNotes(signal.notes ?? '');
  };

  const saveReview = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!selected) return;
    setReviewSaving(true);
    try {
      const updated = await signalsApi.update(selected.id, reviewStatus, reviewNotes || undefined);
      setSelected(updated);
      setItems((current) => current.map((item) => (item.id === updated.id ? updated : item)));
      toast.push('ok', `Signal ${updated.signalCode} updated`);
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setReviewSaving(false);
    }
  };

  const prrTone = (prr?: number) => (prr == null ? 'neutral' : prr >= 2 ? 'danger' : prr >= 1.5 ? 'warn' : 'info');

  return (
    <div className="page">
      <div className="page-hero compact">
        <div>
          <span className="eyebrow">Statistical & AI-assisted detection</span>
          <h1>Signal Detection</h1>
          <p>Disproportionality analysis with PRR and chi-square, enhanced by transparent AI explanations.</p>
        </div>
        {canAnalyze ? (
          <Button variant="primary" onClick={openAnalyze}>
            <Icon name="radar" size={16} /> Run signal analysis
          </Button>
        ) : null}
      </div>

      <Notice tone="info" title="Methodology">
        Signal scoring uses a 2×2 disproportionality table (PRR, chi-square) with configurable minimum case
        thresholds. AI explanations are advisory and do not establish causality.
      </Notice>

      <Card>
        <div className="toolbar">
          <div className="search-box">
            <Icon name="search" size={16} />
            <input placeholder="Search signal code, title or product" value={query} onChange={(event) => { setQuery(event.target.value); setPage(0); }} />
          </div>
          <select className="compact-select" value={status} onChange={(event) => { setStatus(event.target.value); setPage(0); }}>
            <option value="">All statuses</option>
            {SIGNAL_STATUSES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
          </select>
          <span className="toolbar-count">{totalElements} signals</span>
        </div>

        {error ? <Notice tone="danger" title="Unable to load signals">{error}</Notice> : null}
        {loading ? <Spinner label="Loading signal queue" /> : null}

        {!loading && !error ? (
          <div className="signal-grid">
            {items.map((signal) => (
              <Card key={signal.id} className="signal-card">
                <div className="signal-head">
                  <div>
                    <span className="mono signal-code">{signal.signalCode}</span>
                    <h3>{signal.title}</h3>
                  </div>
                  <Badge status={signal.status} />
                </div>
                <p className="signal-desc">{signal.description}</p>
                <div className="signal-stats">
                  <div>
                    <span>PRR</span>
                    <strong>{signal.prr != null ? signal.prr.toFixed(2) : '—'}</strong>
                    <Badge tone={prrTone(signal.prr)}>observed / expected</Badge>
                  </div>
                  <div>
                    <span>Chi-square</span>
                    <strong>{signal.chiSquare != null ? signal.chiSquare.toFixed(2) : '—'}</strong>
                    <Badge tone="neutral">statistical</Badge>
                  </div>
                  <div>
                    <span>Cases</span>
                    <strong>{signal.caseCount}</strong>
                    <Badge tone="info">{humanize(signal.source)}</Badge>
                  </div>
                </div>
                <div className="signal-foot">
                  <span>{signal.drugName ?? 'Unlinked product'} · detected {formatDate(signal.detectedAt)}</span>
                  <div>
                    {signal.aiGenerated ? <Badge tone="accent"><Icon name="sparkles" size={12} /> AI-assisted</Badge> : null}
                    <Button size="sm" variant="ghost" onClick={() => openReview(signal)}>
                      {canReview ? 'Review' : 'Details'}
                    </Button>
                  </div>
                </div>
              </Card>
            ))}
            {!items.length ? <EmptyState title="No signals match this filter" description="Run an analysis or adjust the filters." /> : null}
          </div>
        ) : null}

        <Pagination page={page} totalPages={totalPages} totalElements={totalElements} onChange={setPage} />
      </Card>

      {analyzeOpen ? (
        <Modal
          title="Run signal analysis"
          subtitle="Disproportionality screen for a product–event pair"
          onClose={() => setAnalyzeOpen(false)}
          wide
        >
          <form className="form-stack" onSubmit={runAnalysis}>
            <div className="form-grid">
              <Field label="Product" required>
                <select value={analyzeForm.drugId} onChange={(event) => setAnalyzeForm({ ...analyzeForm, drugId: event.target.value })} required>
                  <option value="">Select product</option>
                  {drugs.map((drug) => <option key={drug.id} value={drug.id}>{drug.name} · {drug.drugCode}</option>)}
                </select>
              </Field>
              <Field label="Total cases for product" required>
                <input type="number" min={1} value={analyzeForm.drugTotalCases} onChange={(event) => setAnalyzeForm({ ...analyzeForm, drugTotalCases: Number(event.target.value) })} />
              </Field>
              <Field label="Event term" required>
                <input value={analyzeForm.eventTerm} onChange={(event) => setAnalyzeForm({ ...analyzeForm, eventTerm: event.target.value })} placeholder="e.g. Nausea" required />
              </Field>
              <Field label="Observed event count" required>
                <input type="number" min={1} value={analyzeForm.eventCount} onChange={(event) => setAnalyzeForm({ ...analyzeForm, eventCount: Number(event.target.value) })} />
              </Field>
              <Field label="Background event count" required>
                <input type="number" min={0} value={analyzeForm.backgroundCount} onChange={(event) => setAnalyzeForm({ ...analyzeForm, backgroundCount: Number(event.target.value) })} />
              </Field>
              <Field label="Total background cases" required>
                <input type="number" min={1} value={analyzeForm.totalBackgroundCases} onChange={(event) => setAnalyzeForm({ ...analyzeForm, totalBackgroundCases: Number(event.target.value) })} />
              </Field>
              <Field label="Minimum cases">
                <input type="number" min={1} value={analyzeForm.minCases} onChange={(event) => setAnalyzeForm({ ...analyzeForm, minCases: Number(event.target.value) })} />
              </Field>
              <Field label="Persist result">
                <select value={String(analyzeForm.persist)} onChange={(event) => setAnalyzeForm({ ...analyzeForm, persist: event.target.value === 'true' })}>
                  <option value="true">Save to signal queue</option>
                  <option value="false">Analyze without saving</option>
                </select>
              </Field>
            </div>
            {analyzeError ? <Notice tone="danger">{analyzeError}</Notice> : null}
            {analyzeResult ? (
              <div className="ai-result">
                <SectionHeader title="Analysis result" subtitle="Transparent statistical output" />
                <pre>{JSON.stringify(analyzeResult, null, 2)}</pre>
              </div>
            ) : null}
            <div className="modal-actions">
              <Button type="button" variant="ghost" onClick={() => setAnalyzeOpen(false)}>Close</Button>
              <Button type="submit" variant="primary" loading={analyzing}>Run analysis</Button>
            </div>
          </form>
        </Modal>
      ) : null}

      {selected ? (
        <Modal
          title={selected.title}
          subtitle={`${selected.signalCode} · ${selected.drugName ?? 'unlinked product'}`}
          onClose={() => setSelected(null)}
        >
          <div className="detail-stack">
            <div className="detail-topline">
              <Badge status={selected.status} />
              <Badge tone={prrTone(selected.prr)}>PRR {selected.prr?.toFixed(2) ?? '—'}</Badge>
              <Badge tone="neutral">χ² {selected.chiSquare?.toFixed(2) ?? '—'}</Badge>
              <Badge tone="info">{selected.caseCount} cases</Badge>
            </div>
            <p>{selected.description}</p>
            {selected.explanation ? (
              <Notice tone="info" title="AI explanation">{selected.explanation}</Notice>
            ) : null}
            <div className="detail-card">
              <dl>
                <div><dt>Source</dt><dd>{humanize(selected.source)}</dd></div>
                <div><dt>Detected</dt><dd>{formatDate(selected.detectedAt)}</dd></div>
                <div><dt>AI model</dt><dd>{selected.aiModelVersion ?? '—'}</dd></div>
                <div><dt>Reviewed by</dt><dd>{selected.reviewedBy ?? '—'}</dd></div>
              </dl>
            </div>
            {canReview ? (
              <form className="form-stack" onSubmit={saveReview}>
                <div className="form-grid">
                  <Field label="Review status" required>
                    <select value={reviewStatus} onChange={(event) => setReviewStatus(event.target.value)}>
                      {SIGNAL_STATUSES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                    </select>
                  </Field>
                </div>
                <Field label="Review notes">
                  <textarea rows={3} value={reviewNotes} onChange={(event) => setReviewNotes(event.target.value)} />
                </Field>
                <Button type="submit" variant="primary" loading={reviewSaving}>Save review</Button>
              </form>
            ) : (
              <Notice tone="info">Read-only access: signal review requires PV Specialist or Administrator role.</Notice>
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
