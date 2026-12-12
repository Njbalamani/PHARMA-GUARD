import { useEffect, useState } from 'react';
import { batchesApi, drugsApi } from '../api/client';
import type { BatchDetail, BatchSummary, DrugOption } from '../api/types';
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

const BATCH_STATUSES = ['MANUFACTURED', 'IN_STORAGE', 'DISTRIBUTED', 'QUARANTINED', 'RECALLED', 'EXPIRED'];
const MOVEMENT_TYPES = ['MANUFACTURED', 'STORAGE', 'TRANSFER', 'DISTRIBUTION', 'RETURN', 'DISPOSAL'];
const INSPECTION_RESULTS = ['PASS', 'FAIL', 'CONDITIONAL'];
const RECALL_CLASSES = ['CLASS_I', 'CLASS_II', 'CLASS_III'];
const RECALL_STATUSES = ['INITIATED', 'ONGOING', 'COMPLETED', 'CANCELLED'];

type BatchTab = 'trace' | 'movement' | 'inspection' | 'recall';

export function BatchesPage() {
  const { hasRole } = useAuth();
  const toast = useToast();
  const canCreate = hasRole('ADMIN', 'PV_SPECIALIST', 'QUALITY_OFFICER');
  const canQuality = hasRole('ADMIN', 'QUALITY_OFFICER');
  const canMove = hasRole('ADMIN', 'QUALITY_OFFICER', 'PV_SPECIALIST');

  const [items, setItems] = useState<BatchSummary[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [drugs, setDrugs] = useState<DrugOption[]>([]);

  const [createOpen, setCreateOpen] = useState(false);
  const [createForm, setCreateForm] = useState({
    drugId: '',
    batchNumber: '',
    manufacturingDate: '',
    expiryDate: '',
    quantityManufactured: 1000,
    quantityAvailable: 1000,
    manufacturingSite: '',
    storageLocation: '',
    releaseDate: '',
    notes: ''
  });
  const [creating, setCreating] = useState(false);
  const [createError, setCreateError] = useState('');

  const [selected, setSelected] = useState<BatchDetail | null>(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [tab, setTab] = useState<BatchTab>('trace');

  const [movementForm, setMovementForm] = useState({
    movementType: 'STORAGE',
    location: '',
    custodian: '',
    quantity: 0,
    notes: ''
  });
  const [inspectionForm, setInspectionForm] = useState({
    inspectionDate: new Date().toISOString().slice(0, 10),
    inspectorName: '',
    result: 'PASS',
    parameters: '',
    findings: '',
    correctiveAction: ''
  });
  const [recallForm, setRecallForm] = useState({
    reason: '',
    classification: 'CLASS_II',
    initiatedAt: new Date().toISOString().slice(0, 10),
    quantityAffected: 0,
    regulatoryBody: '',
    notes: ''
  });
  const [savingAction, setSavingAction] = useState('');
  const [recallUpdates, setRecallUpdates] = useState<Record<string, { status: string; recovered: number }>>({});

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const result = await batchesApi.list({ q: query, status, page: targetPage, size: 20 });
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

  const openDetail = async (id: string) => {
    setDetailLoading(true);
    setTab('trace');
    try {
      const detail = await batchesApi.get(id);
      setSelected(detail);
      setMovementForm((form) => ({ ...form, location: detail.storageLocation ?? '', quantity: 0 }));
      setRecallForm((form) => ({ ...form, quantityAffected: detail.quantityManufactured }));
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setDetailLoading(false);
    }
  };

  const refreshDetail = async () => {
    if (!selected) return;
    const detail = await batchesApi.get(selected.id);
    setSelected(detail);
    return detail;
  };

  const createBatch = async (event: React.FormEvent) => {
    event.preventDefault();
    setCreating(true);
    setCreateError('');
    try {
      const created = await batchesApi.create({
        ...createForm,
        manufacturingSite: createForm.manufacturingSite || null,
        storageLocation: createForm.storageLocation || null,
        releaseDate: createForm.releaseDate || null,
        notes: createForm.notes || null
      });
      toast.push('ok', `Batch ${created.batchNumber} registered`);
      setCreateOpen(false);
      setPage(0);
      await load(0);
      await openDetail(created.id);
    } catch (err) {
      setCreateError(errorMessage(err));
    } finally {
      setCreating(false);
    }
  };

  const changeStatus = async (nextStatus: string) => {
    if (!selected) return;
    setSavingAction('status');
    try {
      const detail = await batchesApi.updateStatus(selected.id, nextStatus);
      setSelected(detail);
      toast.push('ok', `Batch status updated to ${humanize(nextStatus)}`);
      await load();
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setSavingAction('');
    }
  };

  const addMovement = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!selected) return;
    setSavingAction('movement');
    try {
      await batchesApi.addMovement(selected.id, {
        ...movementForm,
        custodian: movementForm.custodian || null,
        notes: movementForm.notes || null,
        occurredAt: new Date().toISOString()
      });
      await refreshDetail();
      setMovementForm((form) => ({ ...form, quantity: 0, notes: '' }));
      toast.push('ok', 'Movement recorded');
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setSavingAction('');
    }
  };

  const addInspection = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!selected) return;
    setSavingAction('inspection');
    try {
      await batchesApi.addInspection(selected.id, inspectionForm);
      await refreshDetail();
      toast.push('ok', 'Quality inspection recorded');
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setSavingAction('');
    }
  };

  const initiateRecall = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!selected) return;
    setSavingAction('recall');
    try {
      await batchesApi.addRecall(selected.id, {
        ...recallForm,
        regulatoryBody: recallForm.regulatoryBody || null,
        notes: recallForm.notes || null
      });
      await refreshDetail();
      await load();
      toast.push('ok', 'Recall initiated');
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setSavingAction('');
    }
  };

  const updateRecall = async (recallId: string) => {
    const next = recallUpdates[recallId];
    if (!selected || !next) return;
    setSavingAction(recallId);
    try {
      await batchesApi.updateRecall(recallId, next.status, next.recovered);
      await refreshDetail();
      toast.push('ok', 'Recall status updated');
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setSavingAction('');
    }
  };

  return (
    <div className="page">
      <div className="page-hero compact">
        <div>
          <span className="eyebrow">Manufacturing & distribution control</span>
          <h1>Batch Traceability</h1>
          <p>End-to-end batch lineage with quality inspections, movements and recall management.</p>
        </div>
        {canCreate ? (
          <Button variant="primary" onClick={() => { setCreateForm({ drugId: '', batchNumber: '', manufacturingDate: '', expiryDate: '', quantityManufactured: 1000, quantityAvailable: 1000, manufacturingSite: '', storageLocation: '', releaseDate: '', notes: '' }); setCreateError(''); setCreateOpen(true); }}>
            <Icon name="plus" size={16} /> Register batch
          </Button>
        ) : null}
      </div>

      <Card>
        <div className="toolbar">
          <div className="search-box">
            <Icon name="search" size={16} />
            <input placeholder="Search batch number or product" value={query} onChange={(event) => { setQuery(event.target.value); setPage(0); }} />
          </div>
          <select className="compact-select" value={status} onChange={(event) => { setStatus(event.target.value); setPage(0); }}>
            <option value="">All statuses</option>
            {BATCH_STATUSES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
          </select>
          <span className="toolbar-count">{totalElements} batches</span>
        </div>

        {error ? <Notice tone="danger" title="Unable to load batches">{error}</Notice> : null}
        {loading ? <Spinner label="Loading batch records" /> : null}

        {!loading && !error ? (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Batch</th>
                  <th>Product</th>
                  <th>Manufactured</th>
                  <th>Expiry</th>
                  <th>Available / total</th>
                  <th>Status</th>
                  <th>Storage</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {items.map((item) => (
                  <tr key={item.id} className="clickable" onClick={() => void openDetail(item.id)}>
                    <td className="mono">{item.batchNumber}</td>
                    <td>{item.drugName}</td>
                    <td>{formatDate(item.manufacturingDate)}</td>
                    <td>
                      <span className={item.expired ? 'text-danger' : ''}>{formatDate(item.expiryDate)}</span>
                      {item.expired ? <Badge tone="danger">Expired</Badge> : null}
                    </td>
                    <td>{item.quantityAvailable} / {item.quantityManufactured}</td>
                    <td><Badge status={item.status} /></td>
                    <td>{item.storageLocation ?? '—'}</td>
                    <td><Icon name="chevron" size={16} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
            {!items.length ? <EmptyState title="No batches match this filter" /> : null}
          </div>
        ) : null}

        <Pagination page={page} totalPages={totalPages} totalElements={totalElements} onChange={setPage} />
      </Card>

      {createOpen ? (
        <Modal title="Register batch" subtitle="Create a traceable manufacturing batch" onClose={() => setCreateOpen(false)} wide>
          <form className="form-stack" onSubmit={createBatch}>
            <div className="form-grid">
              <Field label="Product" required>
                <select value={createForm.drugId} onChange={(event) => setCreateForm({ ...createForm, drugId: event.target.value })} required>
                  <option value="">Select product</option>
                  {drugs.map((drug) => <option key={drug.id} value={drug.id}>{drug.name} · {drug.drugCode}</option>)}
                </select>
              </Field>
              <Field label="Batch number" required>
                <input value={createForm.batchNumber} onChange={(event) => setCreateForm({ ...createForm, batchNumber: event.target.value })} required />
              </Field>
              <Field label="Manufacturing date" required>
                <input type="date" value={createForm.manufacturingDate} onChange={(event) => setCreateForm({ ...createForm, manufacturingDate: event.target.value })} required />
              </Field>
              <Field label="Expiry date" required>
                <input type="date" value={createForm.expiryDate} onChange={(event) => setCreateForm({ ...createForm, expiryDate: event.target.value })} required />
              </Field>
              <Field label="Quantity manufactured" required>
                <input type="number" min={1} value={createForm.quantityManufactured} onChange={(event) => setCreateForm({ ...createForm, quantityManufactured: Number(event.target.value) })} />
              </Field>
              <Field label="Quantity available" required>
                <input type="number" min={1} value={createForm.quantityAvailable} onChange={(event) => setCreateForm({ ...createForm, quantityAvailable: Number(event.target.value) })} />
              </Field>
              <Field label="Manufacturing site">
                <input value={createForm.manufacturingSite} onChange={(event) => setCreateForm({ ...createForm, manufacturingSite: event.target.value })} />
              </Field>
              <Field label="Storage location">
                <input value={createForm.storageLocation} onChange={(event) => setCreateForm({ ...createForm, storageLocation: event.target.value })} />
              </Field>
              <Field label="Release date">
                <input type="date" value={createForm.releaseDate} onChange={(event) => setCreateForm({ ...createForm, releaseDate: event.target.value })} />
              </Field>
            </div>
            <Field label="Notes">
              <textarea rows={2} value={createForm.notes} onChange={(event) => setCreateForm({ ...createForm, notes: event.target.value })} />
            </Field>
            {createError ? <Notice tone="danger">{createError}</Notice> : null}
            <div className="modal-actions">
              <Button type="button" variant="ghost" onClick={() => setCreateOpen(false)}>Cancel</Button>
              <Button type="submit" variant="primary" loading={creating}>Register batch</Button>
            </div>
          </form>
        </Modal>
      ) : null}

      {selected ? (
        <Modal
          title={`Batch ${selected.batchNumber}`}
          subtitle={`${selected.drugName} · ${selected.drugCode}`}
          onClose={() => setSelected(null)}
          wide
        >
          {detailLoading ? <Spinner /> : null}
          <div className="detail-topline">
            <Badge status={selected.status} />
            {selected.expired ? <Badge tone="danger">Expired</Badge> : null}
            <span>Mfg {formatDate(selected.manufacturingDate)}</span>
            <span>Exp {formatDate(selected.expiryDate)}</span>
            <span>{selected.quantityAvailable} / {selected.quantityManufactured} available</span>
            {canQuality ? (
              <select
                className="compact-select"
                value={selected.status}
                disabled={savingAction === 'status'}
                onChange={(event) => void changeStatus(event.target.value)}
              >
                {BATCH_STATUSES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
              </select>
            ) : null}
          </div>

          <Tabs
            value={tab}
            onChange={setTab}
            items={[
              { value: 'trace', label: `Trace (${selected.trace.length})` },
              { value: 'movement', label: 'Record movement' },
              { value: 'inspection', label: 'Inspection' },
              { value: 'recall', label: `Recalls (${selected.recalls.length})` }
            ]}
          />

          {tab === 'trace' ? (
            <div className="detail-stack">
              <div className="detail-grid">
                <div className="detail-card">
                  <h4>Batch details</h4>
                  <dl>
                    <div><dt>Manufacturing site</dt><dd>{selected.manufacturingSite ?? '—'}</dd></div>
                    <div><dt>Storage location</dt><dd>{selected.storageLocation ?? '—'}</dd></div>
                    <div><dt>Release date</dt><dd>{formatDate(selected.releaseDate)}</dd></div>
                    <div><dt>Registered</dt><dd>{formatDateTime(selected.createdAt)}</dd></div>
                  </dl>
                </div>
                <div className="detail-card">
                  <h4>Movements ({selected.movements.length})</h4>
                  {selected.movements.map((movement) => (
                    <div className="mini-row" key={movement.id}>
                      <span>{humanize(movement.movementType)} · {movement.quantity} units</span>
                      <span>{movement.location} · {formatDate(movement.occurredAt)}</span>
                    </div>
                  ))}
                  {!selected.movements.length ? <p className="muted">No movements.</p> : null}
                </div>
              </div>
              <SectionHeader title="Batch lineage" subtitle="Chronological trace of every recorded event" />
              <div className="timeline">
                {selected.trace.map((event, index) => (
                  <div className="timeline-item" key={`${event.type}-${index}`}>
                    <span className="timeline-dot" />
                    <div>
                      <strong>{event.title}</strong>
                      <p>{event.detail}</p>
                      <span>{formatDateTime(event.occurredAt)} · {humanize(event.status)}</span>
                    </div>
                  </div>
                ))}
              </div>
              <SectionHeader title="Quality inspections" subtitle="Release testing and findings" />
              {selected.inspections.length ? (
                <div className="table-wrap">
                  <table>
                    <thead><tr><th>Date</th><th>Inspector</th><th>Result</th><th>Findings</th></tr></thead>
                    <tbody>
                      {selected.inspections.map((inspection) => (
                        <tr key={inspection.id}>
                          <td>{formatDate(inspection.inspectionDate)}</td>
                          <td>{inspection.inspectorName}</td>
                          <td><Badge status={inspection.result} /></td>
                          <td>{inspection.findings ?? '—'}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : <p className="muted">No inspections recorded.</p>}
            </div>
          ) : null}

          {tab === 'movement' ? (
            canMove ? (
              <form className="form-stack" onSubmit={addMovement}>
                <div className="form-grid">
                  <Field label="Movement type" required>
                    <select value={movementForm.movementType} onChange={(event) => setMovementForm({ ...movementForm, movementType: event.target.value })}>
                      {MOVEMENT_TYPES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                    </select>
                  </Field>
                  <Field label="Location" required>
                    <input value={movementForm.location} onChange={(event) => setMovementForm({ ...movementForm, location: event.target.value })} required />
                  </Field>
                  <Field label="Custodian">
                    <input value={movementForm.custodian} onChange={(event) => setMovementForm({ ...movementForm, custodian: event.target.value })} />
                  </Field>
                  <Field label="Quantity">
                    <input type="number" min={0} value={movementForm.quantity} onChange={(event) => setMovementForm({ ...movementForm, quantity: Number(event.target.value) })} />
                  </Field>
                </div>
                <Field label="Notes">
                  <textarea rows={2} value={movementForm.notes} onChange={(event) => setMovementForm({ ...movementForm, notes: event.target.value })} />
                </Field>
                <Button type="submit" variant="primary" loading={savingAction === 'movement'}>Record movement</Button>
              </form>
            ) : <Notice tone="warn">Your role cannot record batch movements.</Notice>
          ) : null}

          {tab === 'inspection' ? (
            canQuality ? (
              <form className="form-stack" onSubmit={addInspection}>
                <div className="form-grid">
                  <Field label="Inspection date" required>
                    <input type="date" value={inspectionForm.inspectionDate} onChange={(event) => setInspectionForm({ ...inspectionForm, inspectionDate: event.target.value })} required />
                  </Field>
                  <Field label="Inspector" required>
                    <input value={inspectionForm.inspectorName} onChange={(event) => setInspectionForm({ ...inspectionForm, inspectorName: event.target.value })} required />
                  </Field>
                  <Field label="Result" required>
                    <select value={inspectionForm.result} onChange={(event) => setInspectionForm({ ...inspectionForm, result: event.target.value })}>
                      {INSPECTION_RESULTS.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                    </select>
                  </Field>
                </div>
                <Field label="Parameters">
                  <textarea rows={2} value={inspectionForm.parameters} onChange={(event) => setInspectionForm({ ...inspectionForm, parameters: event.target.value })} />
                </Field>
                <Field label="Findings">
                  <textarea rows={2} value={inspectionForm.findings} onChange={(event) => setInspectionForm({ ...inspectionForm, findings: event.target.value })} />
                </Field>
                <Field label="Corrective action">
                  <input value={inspectionForm.correctiveAction} onChange={(event) => setInspectionForm({ ...inspectionForm, correctiveAction: event.target.value })} />
                </Field>
                <Button type="submit" variant="primary" loading={savingAction === 'inspection'}>Record inspection</Button>
              </form>
            ) : <Notice tone="warn">Quality Officer or Administrator role required for inspections.</Notice>
          ) : null}

          {tab === 'recall' ? (
            <div className="detail-stack">
              {selected.recalls.map((recall) => {
                const update = recallUpdates[recall.id] ?? { status: recall.status, recovered: recall.quantityRecovered };
                return (
                  <div className="recall-card" key={recall.id}>
                    <div className="event-head">
                      <strong>{recall.recallNumber} · {humanize(recall.classification)}</strong>
                      <Badge status={recall.status} />
                    </div>
                    <p>{recall.reason}</p>
                    <div className="event-meta">
                      <span>Initiated {formatDate(recall.initiatedAt)}</span>
                      <span>Affected {recall.quantityAffected}</span>
                      <span>Recovered {recall.quantityRecovered}</span>
                      <span>{recall.regulatoryBody ?? 'No authority recorded'}</span>
                    </div>
                    {canQuality && recall.status !== 'COMPLETED' && recall.status !== 'CANCELLED' ? (
                      <div className="inline-controls">
                        <select
                          value={update.status}
                          onChange={(event) => setRecallUpdates({ ...recallUpdates, [recall.id]: { ...update, status: event.target.value } })}
                        >
                          {RECALL_STATUSES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                        </select>
                        <input
                          type="number"
                          min={0}
                          max={recall.quantityAffected}
                          value={update.recovered}
                          onChange={(event) => setRecallUpdates({ ...recallUpdates, [recall.id]: { ...update, recovered: Number(event.target.value) } })}
                        />
                        <Button size="sm" variant="secondary" loading={savingAction === recall.id} onClick={() => void updateRecall(recall.id)}>
                          Update recall
                        </Button>
                      </div>
                    ) : null}
                  </div>
                );
              })}
              {!selected.recalls.length ? <EmptyState title="No recalls recorded for this batch" /> : null}

              {canQuality && selected.status !== 'RECALLED' ? (
                <form className="inline-form" onSubmit={initiateRecall}>
                  <div className="form-section-title">Initiate recall</div>
                  <Field label="Reason" required>
                    <textarea rows={2} value={recallForm.reason} onChange={(event) => setRecallForm({ ...recallForm, reason: event.target.value })} required />
                  </Field>
                  <div className="form-grid">
                    <Field label="Classification" required>
                      <select value={recallForm.classification} onChange={(event) => setRecallForm({ ...recallForm, classification: event.target.value })}>
                        {RECALL_CLASSES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                      </select>
                    </Field>
                    <Field label="Initiated at" required>
                      <input type="date" value={recallForm.initiatedAt} onChange={(event) => setRecallForm({ ...recallForm, initiatedAt: event.target.value })} required />
                    </Field>
                    <Field label="Quantity affected" required>
                      <input type="number" min={1} value={recallForm.quantityAffected} onChange={(event) => setRecallForm({ ...recallForm, quantityAffected: Number(event.target.value) })} />
                    </Field>
                    <Field label="Regulatory body">
                      <input value={recallForm.regulatoryBody} onChange={(event) => setRecallForm({ ...recallForm, regulatoryBody: event.target.value })} />
                    </Field>
                  </div>
                  <Button type="submit" variant="danger" loading={savingAction === 'recall'}>Initiate recall</Button>
                </form>
              ) : null}
            </div>
          ) : null}

          <div className="modal-actions">
            <Button variant="ghost" onClick={() => setSelected(null)}>Close</Button>
          </div>
        </Modal>
      ) : null}
    </div>
  );
}
