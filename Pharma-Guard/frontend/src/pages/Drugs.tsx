import { useEffect, useMemo, useRef, useState } from 'react';
import { drugsApi } from '../api/client';
import type { DrugDetail, DrugDocument, DrugSummary, DrugVersion, Ingredient, Manufacturer } from '../api/types';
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

type DrugForm = {
  drugCode: string;
  name: string;
  brandName: string;
  genericName: string;
  description: string;
  dosageForm: string;
  strength: string;
  route: string;
  therapeuticCategory: string;
  classification: string;
  status: string;
  approvalNumber: string;
  approvalDate: string;
  safetyInformation: string;
  storageConditions: string;
  manufacturerId: string;
  ingredientIds: string[];
};

const EMPTY_FORM: DrugForm = {
  drugCode: '',
  name: '',
  brandName: '',
  genericName: '',
  description: '',
  dosageForm: 'Tablet',
  strength: '',
  route: 'Oral',
  therapeuticCategory: '',
  classification: 'PRESCRIPTION',
  status: 'ACTIVE',
  approvalNumber: '',
  approvalDate: '',
  safetyInformation: '',
  storageConditions: '',
  manufacturerId: '',
  ingredientIds: []
};

const STATUSES = ['ACTIVE', 'SUSPENDED', 'DISCONTINUED', 'RECALLED', 'INVESTIGATIONAL'];
const CLASSIFICATIONS = ['PRESCRIPTION', 'OVER_THE_COUNTER', 'CONTROLLED', 'BIOLOGIC', 'GENERIC', 'INVESTIGATIONAL'];

export function DrugsPage() {
  const { hasRole } = useAuth();
  const toast = useToast();
  const canWrite = hasRole('ADMIN', 'PV_SPECIALIST');
  const canUpload = hasRole('ADMIN', 'PV_SPECIALIST', 'QUALITY_OFFICER');
  const [items, setItems] = useState<DrugSummary[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [selected, setSelected] = useState<DrugDetail | null>(null);
  const [documents, setDocuments] = useState<DrugDocument[]>([]);
  const [versions, setVersions] = useState<DrugVersion[]>([]);
  const [tab, setTab] = useState<'overview' | 'documents' | 'versions'>('overview');
  const [detailLoading, setDetailLoading] = useState(false);

  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<DrugDetail | null>(null);
  const [form, setForm] = useState<DrugForm>(EMPTY_FORM);
  const [manufacturers, setManufacturers] = useState<Manufacturer[]>([]);
  const [ingredients, setIngredients] = useState<Ingredient[]>([]);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState('');
  const [uploading, setUploading] = useState(false);
  const uploadRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setLoading(true);
      drugsApi
        .list({ q: query, status, page, size: 15 })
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

  const loadDetail = async (id: string, nextTab: typeof tab = 'overview') => {
    setDetailLoading(true);
    setTab(nextTab);
    try {
      const [detail, docs, vers] = await Promise.all([
        drugsApi.get(id),
        drugsApi.documents(id),
        drugsApi.versions(id)
      ]);
      setSelected(detail);
      setDocuments(docs);
      setVersions(vers);
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setDetailLoading(false);
    }
  };

  const openCreate = async () => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setFormError('');
    setFormOpen(true);
    try {
      const [makers, ings] = await Promise.all([drugsApi.manufacturers(), drugsApi.ingredients()]);
      setManufacturers(makers);
      setIngredients(ings);
    } catch {
      setManufacturers([]);
      setIngredients([]);
    }
  };

  const openEdit = async (drug: DrugDetail) => {
    setSelected(null);
    setEditing(drug);
    setFormError('');
    setForm({
      drugCode: drug.drugCode,
      name: drug.name,
      brandName: drug.brandName ?? '',
      genericName: drug.genericName ?? '',
      description: drug.description ?? '',
      dosageForm: drug.dosageForm ?? '',
      strength: drug.strength ?? '',
      route: drug.route ?? '',
      therapeuticCategory: drug.therapeuticCategory ?? '',
      classification: drug.classification,
      status: drug.status,
      approvalNumber: drug.approvalNumber ?? '',
      approvalDate: drug.approvalDate ?? '',
      safetyInformation: drug.safetyInformation ?? '',
      storageConditions: drug.storageConditions ?? '',
      manufacturerId: drug.manufacturer?.id ?? '',
      ingredientIds: drug.activeIngredients.map((ingredient) => ingredient.id)
    });
    setFormOpen(true);
    try {
      const [makers, ings] = await Promise.all([drugsApi.manufacturers(), drugsApi.ingredients()]);
      setManufacturers(makers);
      setIngredients(ings);
    } catch {
      setManufacturers([]);
      setIngredients([]);
    }
  };

  const submitForm = async (event: React.FormEvent) => {
    event.preventDefault();
    setSaving(true);
    setFormError('');
    const payload = {
      ...form,
      brandName: form.brandName || null,
      genericName: form.genericName || null,
      description: form.description || null,
      approvalNumber: form.approvalNumber || null,
      approvalDate: form.approvalDate || null,
      safetyInformation: form.safetyInformation || null,
      storageConditions: form.storageConditions || null,
      manufacturerId: form.manufacturerId || null,
      ingredientIds: form.ingredientIds
    };
    try {
      if (editing) {
        const updated = await drugsApi.update(editing.id, payload, 'Catalog update from PharmaGuard console');
        setSelected(updated);
        await loadDetail(updated.id, 'overview');
        toast.push('ok', 'Drug catalog updated');
      } else {
        const created = await drugsApi.create(payload);
        toast.push('ok', `Created ${created.name}`);
        setPage(0);
        setQuery('');
        setStatus('');
        await loadDetail(created.id, 'overview');
      }
      setFormOpen(false);
    } catch (err) {
      setFormError(errorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const uploadDocument = async (file: File) => {
    if (!selected) return;
    setUploading(true);
    try {
      await drugsApi.uploadDocument(selected.id, file, 'SAFETY', 'Uploaded from console');
      const docs = await drugsApi.documents(selected.id);
      setDocuments(docs);
      toast.push('ok', 'Document uploaded and hashed');
    } catch (err) {
      toast.push('danger', errorMessage(err));
    } finally {
      setUploading(false);
      if (uploadRef.current) uploadRef.current.value = '';
    }
  };

  const removeDocument = async (doc: DrugDocument) => {
    if (!selected) return;
    try {
      await drugsApi.deleteDocument(doc.id);
      setDocuments((current) => current.filter((item) => item.id !== doc.id));
      toast.push('ok', 'Document removed');
    } catch (err) {
      toast.push('danger', errorMessage(err));
    }
  };

  const activeIngredients = useMemo(
    () => new Set(form.ingredientIds),
    [form.ingredientIds]
  );

  return (
    <div className="page">
      <div className="page-hero compact">
        <div>
          <span className="eyebrow">Product master data</span>
          <h1>Drug Catalog</h1>
          <p>Controlled product records with versioned change history and secure document management.</p>
        </div>
        {canWrite ? (
          <Button variant="primary" onClick={openCreate}>
            <Icon name="plus" size={16} /> New product
          </Button>
        ) : null}
      </div>

      <Card>
        <div className="toolbar">
          <div className="search-box">
            <Icon name="search" size={16} />
            <input
              placeholder="Search by name, code, brand or category"
              value={query}
              onChange={(event) => {
                setQuery(event.target.value);
                setPage(0);
              }}
            />
          </div>
          <select
            className="compact-select"
            value={status}
            onChange={(event) => {
              setStatus(event.target.value);
              setPage(0);
            }}
          >
            <option value="">All lifecycle states</option>
            {STATUSES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
          </select>
          <span className="toolbar-count">{totalElements} products</span>
        </div>

        {error ? <Notice tone="danger" title="Unable to load catalog">{error}</Notice> : null}
        {loading ? <Spinner label="Loading catalog" /> : null}

        {!loading && !error ? (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Product</th>
                  <th>Code</th>
                  <th>Category</th>
                  <th>Form</th>
                  <th>Classification</th>
                  <th>Status</th>
                  <th>Version</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {items.map((item) => (
                  <tr key={item.id} onClick={() => void loadDetail(item.id)} className="clickable">
                    <td>
                      <div className="cell-stack">
                        <strong>{item.name}</strong>
                        <span>{item.brandName ?? item.manufacturerName ?? 'Internal product'}</span>
                      </div>
                    </td>
                    <td className="mono">{item.drugCode}</td>
                    <td>{item.therapeuticCategory ?? '—'}</td>
                    <td>{item.dosageForm ?? '—'} {item.strength ? `· ${item.strength}` : ''}</td>
                    <td>{humanize(item.classification)}</td>
                    <td><Badge status={item.status} /></td>
                    <td className="mono">v{item.catalogVersion}</td>
                    <td><Icon name="chevron" size={16} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
            {!items.length ? (
              <EmptyState
                title="No products match this filter"
                description="Adjust the search or create a new catalog record."
              />
            ) : null}
          </div>
        ) : null}

        <Pagination page={page} totalPages={totalPages} totalElements={totalElements} onChange={setPage} />
      </Card>

      {formOpen ? (
        <Modal
          title={editing ? 'Edit product record' : 'Create product record'}
          subtitle={editing ? `Catalog version ${editing.catalogVersion} → ${editing.catalogVersion + 1}` : 'A versioned catalog record will be created'}
          onClose={() => setFormOpen(false)}
          wide
        >
          <form onSubmit={submitForm} className="form-stack">
            <div className="form-grid">
              <Field label="Drug code" required>
                <input value={form.drugCode} onChange={(event) => setForm({ ...form, drugCode: event.target.value })} required />
              </Field>
              <Field label="Product name" required>
                <input value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} required />
              </Field>
              <Field label="Brand name">
                <input value={form.brandName} onChange={(event) => setForm({ ...form, brandName: event.target.value })} />
              </Field>
              <Field label="Generic name">
                <input value={form.genericName} onChange={(event) => setForm({ ...form, genericName: event.target.value })} />
              </Field>
              <Field label="Dosage form">
                <input value={form.dosageForm} onChange={(event) => setForm({ ...form, dosageForm: event.target.value })} />
              </Field>
              <Field label="Strength">
                <input value={form.strength} onChange={(event) => setForm({ ...form, strength: event.target.value })} placeholder="10 mg" />
              </Field>
              <Field label="Route">
                <input value={form.route} onChange={(event) => setForm({ ...form, route: event.target.value })} />
              </Field>
              <Field label="Therapeutic category">
                <input value={form.therapeuticCategory} onChange={(event) => setForm({ ...form, therapeuticCategory: event.target.value })} />
              </Field>
              <Field label="Classification" required>
                <select value={form.classification} onChange={(event) => setForm({ ...form, classification: event.target.value })}>
                  {CLASSIFICATIONS.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                </select>
              </Field>
              <Field label="Lifecycle status" required>
                <select value={form.status} onChange={(event) => setForm({ ...form, status: event.target.value })}>
                  {STATUSES.map((item) => <option key={item} value={item}>{humanize(item)}</option>)}
                </select>
              </Field>
              <Field label="Approval number">
                <input value={form.approvalNumber} onChange={(event) => setForm({ ...form, approvalNumber: event.target.value })} />
              </Field>
              <Field label="Approval date">
                <input type="date" value={form.approvalDate} onChange={(event) => setForm({ ...form, approvalDate: event.target.value })} />
              </Field>
              <Field label="Manufacturer">
                <select value={form.manufacturerId} onChange={(event) => setForm({ ...form, manufacturerId: event.target.value })}>
                  <option value="">Not specified</option>
                  {manufacturers.map((maker) => <option key={maker.id} value={maker.id}>{maker.name}</option>)}
                </select>
              </Field>
              <Field label="Active ingredients" hint="Hold Ctrl/Cmd to select multiple">
                <select
                  multiple
                  value={form.ingredientIds}
                  onChange={(event) =>
                    setForm({
                      ...form,
                      ingredientIds: Array.from(event.target.selectedOptions).map((option) => option.value)
                    })
                  }
                >
                  {ingredients.map((ingredient) => (
                    <option key={ingredient.id} value={ingredient.id}>{ingredient.name}</option>
                  ))}
                </select>
              </Field>
            </div>
            <Field label="Description">
              <textarea rows={2} value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} />
            </Field>
            <Field label="Safety information">
              <textarea rows={3} value={form.safetyInformation} onChange={(event) => setForm({ ...form, safetyInformation: event.target.value })} />
            </Field>
            <Field label="Storage conditions">
              <input value={form.storageConditions} onChange={(event) => setForm({ ...form, storageConditions: event.target.value })} />
            </Field>
            {formError ? <Notice tone="danger">{formError}</Notice> : null}
            <div className="modal-actions">
              <Button type="button" variant="ghost" onClick={() => setFormOpen(false)}>Cancel</Button>
              <Button type="submit" variant="primary" loading={saving}>
                {editing ? 'Save new version' : 'Create product'}
              </Button>
            </div>
          </form>
        </Modal>
      ) : null}

      {selected ? (
        <Modal
          title={selected.name}
          subtitle={`${selected.drugCode} · ${humanize(selected.classification)} · catalog v${selected.catalogVersion}`}
          onClose={() => setSelected(null)}
          wide
        >
          {detailLoading ? <Spinner /> : null}
          <div className="detail-topline">
            <Badge status={selected.status} />
            <span>{selected.therapeuticCategory ?? 'Uncategorized'}</span>
            <span>{selected.dosageForm ?? '—'} {selected.strength ? `· ${selected.strength}` : ''}</span>
            <span>Updated {formatDateTime(selected.updatedAt)}</span>
          </div>
          <Tabs
            value={tab}
            onChange={(value) => setTab(value)}
            items={[
              { value: 'overview', label: 'Overview' },
              { value: 'documents', label: `Documents (${documents.length})` },
              { value: 'versions', label: `Versions (${versions.length})` }
            ]}
          />

          {tab === 'overview' ? (
            <div className="detail-grid">
              <div className="detail-card">
                <h4>Product identity</h4>
                <dl>
                  <div><dt>Brand</dt><dd>{selected.brandName ?? '—'}</dd></div>
                  <div><dt>Generic</dt><dd>{selected.genericName ?? '—'}</dd></div>
                  <div><dt>Route</dt><dd>{selected.route ?? '—'}</dd></div>
                  <div><dt>Manufacturer</dt><dd>{selected.manufacturer?.name ?? '—'}</dd></div>
                  <div><dt>Approval</dt><dd>{selected.approvalNumber ?? '—'}</dd></div>
                  <div><dt>Approval date</dt><dd>{formatDate(selected.approvalDate)}</dd></div>
                </dl>
              </div>
              <div className="detail-card">
                <h4>Ingredients</h4>
                {selected.activeIngredients.length ? (
                  <ul className="pill-list">
                    {selected.activeIngredients.map((ingredient) => (
                      <li key={ingredient.id}>
                        {ingredient.name}
                        {ingredient.controlledSubstance ? <Badge tone="warn">Controlled</Badge> : null}
                      </li>
                    ))}
                  </ul>
                ) : <p className="muted">No ingredients linked.</p>}
              </div>
              <div className="detail-card span-2">
                <h4>Description</h4>
                <p>{selected.description || 'No description recorded.'}</p>
                <h4>Safety information</h4>
                <p>{selected.safetyInformation || 'No safety information recorded.'}</p>
                <h4>Storage conditions</h4>
                <p>{selected.storageConditions || '—'}</p>
              </div>
            </div>
          ) : null}

          {tab === 'documents' ? (
            <div className="detail-section">
              <SectionHeader
                title="Secure documents"
                subtitle="SHA-256 hashed, type-validated and access-controlled"
                actions={canUpload ? (
                  <>
                    <input
                      ref={uploadRef}
                      type="file"
                      hidden
                      accept=".pdf,.png,.jpg,.jpeg"
                      onChange={(event) => {
                        const file = event.target.files?.[0];
                        if (file) void uploadDocument(file);
                      }}
                    />
                    <Button variant="primary" size="sm" loading={uploading} onClick={() => uploadRef.current?.click()}>
                      <Icon name="upload" size={15} /> Upload document
                    </Button>
                  </>
                ) : undefined}
              />
              {documents.length ? (
                <div className="document-list">
                  {documents.map((document) => (
                    <div className="document-row" key={document.id}>
                      <span className="doc-icon"><Icon name="file" /></span>
                      <div>
                        <strong>{document.fileName}</strong>
                        <span>{document.category ?? 'Uncategorized'} · {(document.sizeBytes / 1024).toFixed(1)} KB · {formatDate(document.createdAt)}</span>
                        <code>{document.sha256.slice(0, 24)}…</code>
                      </div>
                      <Button
                        size="sm"
                        variant="ghost"
                        onClick={() => void drugsApi.downloadDocument(document.id, document.fileName)}
                      >
                        <Icon name="download" size={15} />
                      </Button>
                      {canUpload ? (
                        <Button size="sm" variant="ghost" onClick={() => void removeDocument(document)}>
                          <Icon name="close" size={15} />
                        </Button>
                      ) : null}
                    </div>
                  ))}
                </div>
              ) : <EmptyState title="No documents uploaded" description="Upload PDF or image evidence to this product." />}
            </div>
          ) : null}

          {tab === 'versions' ? (
            <div className="timeline">
              {versions.map((version) => (
                <div className="timeline-item" key={version.id}>
                  <span className="timeline-dot" />
                  <div>
                    <strong>Version {version.versionNumber}</strong>
                    <p>{version.changeSummary ?? 'Catalog update'}</p>
                    <span>{version.changedBy} · {formatDateTime(version.createdAt)}</span>
                  </div>
                </div>
              ))}
            </div>
          ) : null}

          <div className="modal-actions">
            {canWrite ? (
              <Button variant="secondary" onClick={() => void openEdit(selected)}>
                Edit product
              </Button>
            ) : null}
            <Button variant="ghost" onClick={() => setSelected(null)}>Close</Button>
          </div>
        </Modal>
      ) : null}
    </div>
  );
}
