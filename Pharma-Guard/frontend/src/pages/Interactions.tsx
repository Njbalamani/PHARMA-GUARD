import { useEffect, useState } from 'react';
import { drugsApi, interactionsApi } from '../api/client';
import type { DrugOption, InteractionCheck, InteractionView } from '../api/types';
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

const SEVERITIES = ['MINOR', 'MODERATE', 'MAJOR', 'CONTRAINDICATED', 'UNKNOWN'];

export function InteractionsPage() {
  const { hasRole } = useAuth();
  const toast = useToast();
  const canCreate = hasRole('ADMIN', 'PV_SPECIALIST');

  const [items, setItems] = useState<InteractionView[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [drugs, setDrugs] = useState<DrugOption[]>([]);

  const [checkA, setCheckA] = useState('');
  const [checkB, setCheckB] = useState('');
  const [checking, setChecking] = useState(false);
  const [checkResult, setCheckResult] = useState<InteractionCheck | null>(null);
  const [checkError, setCheckError] = useState('');

  const [createOpen, setCreateOpen] = useState(false);
  const [createForm, setCreateForm] = useState({
    drugAId: '',
    drugBId: '',
    severity: 'MODERATE',
    mechanism: '',
    evidenceSummary: '',
    sourceDataset: '',
    sourceReference: '',
    validated: false
  });
  const [creating, setCreating] = useState(false);
  const [createError, setCreateError] = useState('');

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const result = await interactionsApi.list({ q: query, page: targetPage, size: 20 });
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
  }, [query, page]);

  useEffect(() => {
    drugsApi.options().then(setDrugs).catch(() => setDrugs([]));
  }, []);

  const runCheck = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!checkA || !checkB || checkA === checkB) {
      setCheckError('Select two different products to check.');
      return;
    }
    setChecking(true);
    setCheckError('');
    setCheckResult(null);
    try {
      setCheckResult(await interactionsApi.check(checkA, checkB));
    } catch (err) {
      setCheckError(errorMessage(err));
    } finally {
      setChecking(false);
    }
  };

  const createInteraction = async (event: React.FormEvent) => {
    event.preventDefault();
    setCreating(true);
    setCreateError('');
    try {
      await interactionsApi.create({
        ...createForm,
        mechanism: createForm.mechanism || null,
        evidenceSummary: createForm.evidenceSummary || null,
        sourceReference: createForm.sourceReference || null
      });
      toast.push('ok', 'Interaction record created');
      setCreateOpen(false);
      setPage(0);
      await load(0);
    } catch (err) {
      setCreateError(errorMessage(err));
    } finally {
      setCreating(false);
    }
  };

  const severityTone = (severity: string) =>
    severity === 'CONTRAINDICATED' || severity === 'MAJOR' ? 'danger' : severity === 'MODERATE' ? 'warn' : 'info';

  return (
    <div className="page">
      <div className="page-hero compact">
        <div>
          <span className="eyebrow">Medication safety knowledge base</span>
          <h1>Drug Interactions</h1>
          <p>Screen product pairs for known interactions, severity and supporting evidence.</p>
        </div>
        {canCreate ? (
          <Button variant="primary" onClick={() => { setCreateError(''); setCreateOpen(true); }}>
            <Icon name="plus" size={16} /> Add interaction
          </Button>
        ) : null}
      </div>

      <div className="split-grid">
        <Card className="check-card">
          <SectionHeader title="Interaction checker" subtitle="Select two products to screen" />
          <form className="form-stack" onSubmit={runCheck}>
            <div className="form-grid">
              <Field label="Product A" required>
                <select value={checkA} onChange={(event) => setCheckA(event.target.value)} required>
                  <option value="">Select product</option>
                  {drugs.map((drug) => <option key={drug.id} value={drug.id}>{drug.name} · {drug.drugCode}</option>)}
                </select>
              </Field>
              <Field label="Product B" required>
                <select value={checkB} onChange={(event) => setCheckB(event.target.value)} required>
                  <option value="">Select product</option>
                  {drugs.map((drug) => <option key={drug.id} value={drug.id}>{drug.name} · {drug.drugCode}</option>)}
                </select>
              </Field>
            </div>
            <Button type="submit" variant="primary" loading={checking}>
              <Icon name="link" size={16} /> Check interaction
            </Button>
          </form>

          {checkError ? <Notice tone="danger">{checkError}</Notice> : null}
          {checkResult ? (
            <div className="detail-stack">
              {checkResult.warnings.length ? (
                <Notice tone="warn" title="Check warnings">
                  <ul className="plain-list">{checkResult.warnings.map((warning) => <li key={warning}>{warning}</li>)}</ul>
                </Notice>
              ) : null}
              {!checkResult.found ? (
                <Notice tone="ok" title="No documented interaction">{checkResult.disclaimer || 'No interaction record found for this pair.'}</Notice>
              ) : (
                checkResult.interactions.map((interaction) => (
                  <div className="interaction-result" key={interaction.id}>
                    <div className="event-head">
                      <strong>{interaction.drugAName} + {interaction.drugBName}</strong>
                      <Badge tone={severityTone(interaction.severity)}>{humanize(interaction.severity)}</Badge>
                    </div>
                    {interaction.mechanism ? <p><b>Mechanism:</b> {interaction.mechanism}</p> : null}
                    {interaction.evidenceSummary ? <p>{interaction.evidenceSummary}</p> : null}
                    <div className="event-meta">
                      <span>{interaction.sourceDataset}</span>
                      {interaction.sourceReference ? <span>{interaction.sourceReference}</span> : null}
                      <span>{interaction.validated ? `Validated by ${interaction.reviewedBy ?? 'reviewer'}` : 'Not yet validated'}</span>
                    </div>
                  </div>
                ))
              )}
              {checkResult.disclaimer ? <p className="ai-footnote">{checkResult.disclaimer}</p> : null}
            </div>
          ) : null}
        </Card>

        <Card>
          <SectionHeader title="Interaction directory" subtitle="Curated datasets and validation state" />
          <div className="toolbar">
            <div className="search-box">
              <Icon name="search" size={16} />
              <input placeholder="Search product or mechanism" value={query} onChange={(event) => { setQuery(event.target.value); setPage(0); }} />
            </div>
            <span className="toolbar-count">{totalElements} records</span>
          </div>

          {error ? <Notice tone="danger" title="Unable to load interactions">{error}</Notice> : null}
          {loading ? <Spinner label="Loading interactions" /> : null}

          {!loading && !error ? (
            <div className="interaction-list">
              {items.map((interaction) => (
                <div className="interaction-row" key={interaction.id}>
                  <div>
                    <div className="interaction-pair">
                      <strong>{interaction.drugAName}</strong>
                      <Icon name="link" size={14} />
                      <strong>{interaction.drugBName}</strong>
                    </div>
                    <p>{interaction.evidenceSummary ?? interaction.mechanism ?? 'No summary provided.'}</p>
                    <div className="event-meta">
                      <span>{interaction.sourceDataset}</span>
                      <span>Updated {formatDate(interaction.updatedAt)}</span>
                    </div>
                  </div>
                  <div className="interaction-badges">
                    <Badge tone={severityTone(interaction.severity)}>{humanize(interaction.severity)}</Badge>
                    <Badge tone={interaction.validated ? 'ok' : 'neutral'}>{interaction.validated ? 'Validated' : 'Unvalidated'}</Badge>
                  </div>
                </div>
              ))}
              {!items.length ? <EmptyState title="No interaction records match this search" /> : null}
            </div>
          ) : null}

          <Pagination page={page} totalPages={totalPages} totalElements={totalElements} onChange={setPage} />
        </Card>
      </div>

      {createOpen ? (
        <Modal title="Add interaction record" subtitle="Record a documented drug–drug interaction" onClose={() => setCreateOpen(false)} wide>
          <form className="form-stack" onSubmit={createInteraction}>
            <div className="form-grid">
              <Field label="Product A" required>
                <select value={createForm.drugAId} onChange={(event) => setCreateForm({ ...createForm, drugAId: event.target.value })} required>
                  <option value="">Select product</option>
                  {drugs.map((drug) => <option key={drug.id} value={drug.id}>{drug.name} · {drug.drugCode}</option>)}
                </select>
              </Field>
              <Field label="Product B" required>
                <select value={createForm.drugBId} onChange={(event) => setCreateForm({ ...createForm, drugBId: event.target.value })} required>
                  <option value="">Select product</option>
                  {drugs.map((drug) => <option key={drug.id} value={drug.id}>{drug.name} · {drug.drugCode}</option>)}
                </select>
              </Field>
              <Field label="Severity" required>
                <select value={createForm.severity} onChange={(event) => setCreateForm({ ...createForm, severity: event.target.value })}>
                  {SEVERITIES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                </select>
              </Field>
              <Field label="Source dataset" required>
                <input value={createForm.sourceDataset} onChange={(event) => setCreateForm({ ...createForm, sourceDataset: event.target.value })} placeholder="e.g. In-house formulary" required />
              </Field>
              <Field label="Source reference">
                <input value={createForm.sourceReference} onChange={(event) => setCreateForm({ ...createForm, sourceReference: event.target.value })} />
              </Field>
              <Field label="Validated">
                <select value={String(createForm.validated)} onChange={(event) => setCreateForm({ ...createForm, validated: event.target.value === 'true' })}>
                  <option value="false">No</option>
                  <option value="true">Yes</option>
                </select>
              </Field>
            </div>
            <Field label="Mechanism">
              <textarea rows={2} value={createForm.mechanism} onChange={(event) => setCreateForm({ ...createForm, mechanism: event.target.value })} />
            </Field>
            <Field label="Evidence summary">
              <textarea rows={3} value={createForm.evidenceSummary} onChange={(event) => setCreateForm({ ...createForm, evidenceSummary: event.target.value })} />
            </Field>
            {createError ? <Notice tone="danger">{createError}</Notice> : null}
            <div className="modal-actions">
              <Button type="button" variant="ghost" onClick={() => setCreateOpen(false)}>Cancel</Button>
              <Button type="submit" variant="primary" loading={creating}>Create record</Button>
            </div>
          </form>
        </Modal>
      ) : null}
    </div>
  );
}
