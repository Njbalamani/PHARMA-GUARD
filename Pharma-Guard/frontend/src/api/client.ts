import type {
  AuthResponse,
  AuditView,
  BatchDetail,
  BatchSummary,
  CaseDetail,
  CaseSummary,
  Dashboard,
  DrugDetail,
  DrugDocument,
  DrugOption,
  DrugSummary,
  DrugVersion,
  Ingredient,
  InteractionCheck,
  InteractionView,
  Manufacturer,
  Page,
  PatientSensitiveView,
  RecallRecord,
  ReportView,
  ReporterSensitiveView,
  SignalView,
  User
} from './types';

const TOKEN_KEY = 'pharmaguard.token';
const API_BASE = (import.meta.env.VITE_API_BASE_URL as string | undefined) ?? '/api';

export class ApiError extends Error {
  status: number;
  details?: unknown;

  constructor(status: number, message: string, details?: unknown) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.details = details;
  }
}

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

type Query = Record<string, string | number | boolean | null | undefined>;

function queryString(query?: Query): string {
  if (!query) return '';
  const params = new URLSearchParams();
  Object.entries(query).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      params.set(key, String(value));
    }
  });
  const encoded = params.toString();
  return encoded ? `?${encoded}` : '';
}

async function parseError(response: Response): Promise<ApiError> {
  let message = `${response.status} ${response.statusText}`;
  let details: unknown;
  try {
    const body = await response.json();
    details = body;
    message = body.message || body.error || message;
  } catch {
    // non-JSON error
  }
  return new ApiError(response.status, message, details);
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getToken();
  const headers = new Headers(options.headers);
  if (token) headers.set('Authorization', `Bearer ${token}`);
  if (options.body && !(options.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }
  let response: Response;
  try {
    response = await fetch(`${API_BASE}${path}`, { ...options, headers });
  } catch {
    throw new ApiError(0, 'Unable to reach the PharmaGuard API. Confirm the backend is running.');
  }
  if (response.status === 401 && !path.startsWith('/auth/login')) {
    setToken(null);
    window.dispatchEvent(new Event('pharmaguard:unauthorized'));
  }
  if (!response.ok) throw await parseError(response);
  if (response.status === 204) return undefined as T;
  const text = await response.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

function jsonBody(value: unknown): string {
  return JSON.stringify(value);
}

function listQuery(params: { q?: string; status?: string; page?: number; size?: number }): Query {
  return { q: params.q, status: params.status, page: params.page ?? 0, size: params.size ?? 25 };
}

export const authApi = {
  login: (username: string, password: string) =>
    request<AuthResponse>('/auth/login', { method: 'POST', body: jsonBody({ username, password }) }),
  me: () => request<User>('/auth/me'),
  users: () => request<User[]>('/auth/users'),
  createUser: (payload: {
    username: string;
    password: string;
    fullName: string;
    email: string;
    role: string;
  }) => request<User>('/auth/users', { method: 'POST', body: jsonBody(payload) })
};

export const analyticsApi = {
  dashboard: () => request<Dashboard>('/analytics/dashboard')
};

export const drugsApi = {
  list: (params: { q?: string; status?: string; page?: number; size?: number } = {}) =>
    request<Page<DrugSummary>>(`/drugs${queryString(listQuery(params))}`),
  options: () => request<DrugOption[]>('/drugs/options'),
  get: (id: string) => request<DrugDetail>(`/drugs/${id}`),
  create: (payload: Record<string, unknown>) =>
    request<DrugDetail>('/drugs', { method: 'POST', body: jsonBody(payload) }),
  update: (id: string, payload: Record<string, unknown>, changeSummary?: string) =>
    request<DrugDetail>(`/drugs/${id}${queryString({ changeSummary })}`, {
      method: 'PUT',
      body: jsonBody(payload)
    }),
  versions: (id: string) => request<DrugVersion[]>(`/drugs/${id}/versions`),
  documents: (id: string) => request<DrugDocument[]>(`/drugs/${id}/documents`),
  uploadDocument: (id: string, file: File, category?: string, description?: string) => {
    const form = new FormData();
    form.append('file', file);
    return request<DrugDocument>(`/drugs/${id}/documents${queryString({ category, description })}`, {
      method: 'POST',
      body: form
    });
  },
  downloadDocument: async (documentId: string, fileName: string) => {
    const headers = new Headers();
    const token = getToken();
    if (token) headers.set('Authorization', `Bearer ${token}`);
    const response = await fetch(`${API_BASE}/drugs/documents/${documentId}/download`, { headers });
    if (!response.ok) throw await parseError(response);
    const blob = await response.blob();
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = fileName;
    link.click();
    URL.revokeObjectURL(url);
  },
  deleteDocument: (documentId: string) =>
    request<void>(`/drugs/documents/${documentId}`, { method: 'DELETE' }),
  manufacturers: () => request<Manufacturer[]>('/manufacturers'),
  ingredients: () => request<Ingredient[]>('/ingredients')
};

export const casesApi = {
  list: (params: { q?: string; status?: string; drugId?: string; page?: number; size?: number } = {}) =>
    request<Page<CaseSummary>>(
      `/cases${queryString({ ...listQuery(params), drugId: params.drugId })}`
    ),
  get: (id: string) => request<CaseDetail>(`/cases/${id}`),
  create: (payload: Record<string, unknown>) =>
    request<CaseDetail>('/cases', { method: 'POST', body: jsonBody(payload) }),
  addEvent: (id: string, payload: Record<string, unknown>) =>
    request<CaseDetail>(`/cases/${id}/events`, { method: 'POST', body: jsonBody(payload) }),
  addAssessment: (id: string, payload: Record<string, unknown>) =>
    request<CaseDetail>(`/cases/${id}/assessments`, { method: 'POST', body: jsonBody(payload) }),
  submit: (id: string) => request<CaseDetail>(`/cases/${id}/submit`, { method: 'POST' }),
  startReview: (id: string) => request<CaseDetail>(`/cases/${id}/start-review`, { method: 'POST' }),
  review: (id: string, decision: string, comments?: string) =>
    request<CaseDetail>(`/cases/${id}/review`, {
      method: 'POST',
      body: jsonBody({ decision, reviewStage: 'CLINICAL_REVIEW', comments })
    }),
  close: (id: string) => request<CaseDetail>(`/cases/${id}/close`, { method: 'POST' }),
  followUp: (id: string, comments: string) =>
    request<CaseDetail>(`/cases/${id}/follow-up`, { method: 'POST', body: jsonBody({ comments }) }),
  patient: (id: string) => request<PatientSensitiveView>(`/cases/${id}/patient`),
  reporter: (id: string) => request<ReporterSensitiveView>(`/cases/${id}/reporter`),
  classify: (id: string) => request<Record<string, unknown>>(`/cases/${id}/ai/classify`, { method: 'POST' }),
  summarize: (id: string) => request<Record<string, unknown>>(`/cases/${id}/ai/summarize`, { method: 'POST' }),
  prioritize: (id: string) => request<Record<string, unknown>>(`/cases/${id}/ai/prioritize`, { method: 'POST' }),
  duplicates: (id: string) => request<Record<string, unknown>>(`/cases/${id}/ai/duplicates`, { method: 'POST' }),
  reports: (id: string) => request<ReportView[]>(`/cases/${id}/reports`)
};

export const signalsApi = {
  list: (params: { q?: string; status?: string; page?: number; size?: number } = {}) =>
    request<Page<SignalView>>(`/signals${queryString(listQuery(params))}`),
  update: (id: string, status: string, notes?: string) =>
    request<SignalView>(`/signals/${id}`, { method: 'PATCH', body: jsonBody({ status, notes }) }),
  analyze: (payload: Record<string, unknown>) =>
    request<Record<string, unknown>>('/signals/analyze', { method: 'POST', body: jsonBody(payload) })
};

export const batchesApi = {
  list: (params: { q?: string; status?: string; page?: number; size?: number } = {}) =>
    request<Page<BatchSummary>>(`/batches${queryString(listQuery(params))}`),
  get: (id: string) => request<BatchDetail>(`/batches/${id}`),
  create: (payload: Record<string, unknown>) =>
    request<BatchDetail>('/batches', { method: 'POST', body: jsonBody(payload) }),
  updateStatus: (id: string, status: string) =>
    request<BatchDetail>(`/batches/${id}/status`, { method: 'PATCH', body: jsonBody({ status }) }),
  addMovement: (id: string, payload: Record<string, unknown>) =>
    request<BatchDetail>(`/batches/${id}/movements`, { method: 'POST', body: jsonBody(payload) }),
  addInspection: (id: string, payload: Record<string, unknown>) =>
    request<BatchDetail>(`/batches/${id}/inspections`, { method: 'POST', body: jsonBody(payload) }),
  addRecall: (id: string, payload: Record<string, unknown>) =>
    request<BatchDetail>(`/batches/${id}/recalls`, { method: 'POST', body: jsonBody(payload) }),
  updateRecall: (recallId: string, status: string, quantityRecovered?: number) =>
    request<RecallRecord>(`/batches/recalls/${recallId}/status`, {
      method: 'PATCH',
      body: jsonBody({ status, quantityRecovered })
    })
};

export const interactionsApi = {
  list: (params: { q?: string; page?: number; size?: number } = {}) =>
    request<Page<InteractionView>>(`/interactions${queryString(listQuery(params))}`),
  check: (drugAId: string, drugBId: string) =>
    request<InteractionCheck>(`/interactions/check${queryString({ drugAId, drugBId })}`),
  create: (payload: Record<string, unknown>) =>
    request<InteractionView>('/interactions', { method: 'POST', body: jsonBody(payload) })
};

export const reportsApi = {
  list: (params: { q?: string; status?: string; page?: number; size?: number } = {}) =>
    request<Page<ReportView>>(`/reports${queryString(listQuery(params))}`),
  byCase: (caseId: string) => request<ReportView[]>(`/reports/case/${caseId}`),
  create: (caseId: string, payload: Record<string, unknown>) =>
    request<ReportView>(`/reports/case/${caseId}`, { method: 'POST', body: jsonBody(payload) }),
  updateStatus: (id: string, status: string, notes?: string) =>
    request<ReportView>(`/reports/${id}/status`, { method: 'PATCH', body: jsonBody({ status, notes }) })
};

export const auditApi = {
  list: (params: { username?: string; action?: string; page?: number; size?: number } = {}) =>
    request<Page<AuditView>>(`/audit${queryString({ ...params, size: params.size ?? 50 })}`)
};
