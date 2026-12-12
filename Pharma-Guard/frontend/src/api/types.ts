export type Role = 'ADMIN' | 'PV_SPECIALIST' | 'QUALITY_OFFICER' | 'RESEARCHER' | 'AUDITOR';

export interface User {
  id: string;
  username: string;
  fullName: string;
  email: string;
  role: Role;
  enabled: boolean;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresInMinutes: number;
  user: User;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface Manufacturer {
  id: string;
  name: string;
  country?: string;
  contactEmail?: string;
  contactPhone?: string;
  licenseNumber?: string;
  website?: string;
  active: boolean;
}

export interface Ingredient {
  id: string;
  name: string;
  casNumber?: string;
  typicalStrength?: string;
  controlledSubstance: boolean;
  description?: string;
}

export type DrugOption = Pick<DrugSummary, 'id' | 'drugCode' | 'name' | 'strength' | 'dosageForm'>;

export interface DrugSummary {
  id: string;
  drugCode: string;
  name: string;
  brandName?: string;
  therapeuticCategory?: string;
  dosageForm?: string;
  strength?: string;
  status: string;
  classification: string;
  manufacturerName?: string;
  catalogVersion: number;
  createdAt: string;
}

export interface DrugDetail extends DrugSummary {
  genericName?: string;
  description?: string;
  route?: string;
  approvalNumber?: string;
  approvalDate?: string;
  safetyInformation?: string;
  storageConditions?: string;
  createdBy?: string;
  updatedAt?: string;
  manufacturer?: Manufacturer;
  activeIngredients: Ingredient[];
}

export interface DrugDocument {
  id: string;
  fileName: string;
  contentType: string;
  sizeBytes: number;
  sha256: string;
  category?: string;
  description?: string;
  uploadedBy: string;
  createdAt: string;
}

export interface DrugVersion {
  id: string;
  versionNumber: number;
  changeSummary?: string;
  changedBy: string;
  createdAt: string;
  snapshot?: string;
}

export interface PatientView {
  pseudonym: string;
  ageGroup: string;
  sex: string;
  weightKg?: number;
  country?: string;
}

export interface PatientSensitiveView extends PatientView {
  id: string;
  medicalHistory?: string;
  concomitantMedications?: string;
  notes?: string;
}

export interface ReporterView {
  id: string;
  name: string;
  reporterType: string;
  organization?: string;
  country?: string;
  consentToContact: boolean;
}

export interface ReporterSensitiveView extends ReporterView {
  email?: string;
  phone?: string;
}

export interface AdverseEvent {
  id: string;
  eventTerm: string;
  meddraCode?: string;
  description?: string;
  severity: string;
  seriousness: string;
  onsetDate?: string;
  resolutionDate?: string;
  outcome: string;
  causality: string;
  actionTaken?: string;
}

export interface CaseSummary {
  id: string;
  caseNumber: string;
  drugId: string;
  drugName: string;
  status: string;
  seriousness: string;
  severity: string;
  outcome: string;
  receivedDate: string;
  followUpCount: number;
  priorityScore?: number;
  assignedTo?: string;
  aiClassifiedCategory?: string;
  createdAt: string;
}

export interface CaseDetail extends CaseSummary {
  initialReportDate?: string;
  narrative: string;
  caseType?: string;
  closedDate?: string;
  aiSummary?: string;
  aiModelVersion?: string;
  patient?: PatientView;
  reporter?: ReporterView;
  adverseEvents: AdverseEvent[];
  assessments: SafetyAssessment[];
  reviews: CaseReview[];
  updatedAt?: string;
}

export interface SafetyAssessment {
  id: string;
  assessmentType: string;
  conclusion: string;
  rationale?: string;
  assessedBy: string;
  assessedAt: string;
}

export interface CaseReview {
  id: string;
  decision: string;
  reviewStage: string;
  comments?: string;
  reviewer: string;
  createdAt: string;
}

export interface SignalView {
  id: string;
  signalCode: string;
  drugId?: string;
  drugName?: string;
  title: string;
  description: string;
  source: string;
  status: string;
  caseCount: number;
  prr?: number;
  chiSquare?: number;
  detectedAt: string;
  reviewedBy?: string;
  aiGenerated: boolean;
  aiModelVersion?: string;
  explanation?: string;
  notes?: string;
}

export interface InteractionView {
  id: string;
  drugAId: string;
  drugAName: string;
  drugBId: string;
  drugBName: string;
  severity: string;
  mechanism?: string;
  evidenceSummary?: string;
  sourceDataset: string;
  sourceReference?: string;
  validated: boolean;
  reviewedBy?: string;
  reviewedAt?: string;
  updatedAt?: string;
}

export interface InteractionCheck {
  found: boolean;
  interactions: InteractionView[];
  warnings: string[];
  disclaimer: string;
}

export interface BatchSummary {
  id: string;
  batchNumber: string;
  drugId: string;
  drugName: string;
  manufacturingDate: string;
  expiryDate: string;
  quantityManufactured: number;
  quantityAvailable: number;
  status: string;
  storageLocation?: string;
  expired: boolean;
}

export interface TraceEvent {
  type: string;
  title: string;
  detail: string;
  occurredAt: string;
  status: string;
}

export interface BatchMovement {
  id: string;
  movementType: string;
  location?: string;
  custodian?: string;
  occurredAt: string;
  quantity: number;
  notes?: string;
}

export interface QualityInspection {
  id: string;
  inspectionDate: string;
  inspectorName: string;
  result: string;
  parameters?: string;
  findings?: string;
  correctiveAction?: string;
}

export interface RecallRecord {
  id: string;
  recallNumber: string;
  reason: string;
  classification: string;
  status: string;
  initiatedAt: string;
  completedAt?: string;
  quantityAffected: number;
  quantityRecovered: number;
  regulatoryBody?: string;
  notes?: string;
}

export interface BatchDetail extends BatchSummary {
  drugCode: string;
  manufacturingSite?: string;
  releaseDate?: string;
  notes?: string;
  createdAt: string;
  movements: BatchMovement[];
  inspections: QualityInspection[];
  recalls: RecallRecord[];
  trace: TraceEvent[];
}

export interface ReportView {
  id: string;
  caseId: string;
  caseNumber: string;
  reportNumber: string;
  reportType: string;
  status: string;
  regulatoryAuthority: string;
  dueDate?: string;
  submittedAt?: string;
  approvedBy?: string;
  contentSummary?: string;
  version: number;
  notes?: string;
  createdAt: string;
  updatedAt?: string;
}

export interface AuditView {
  id: string;
  username: string;
  role: string;
  action: string;
  entityType: string;
  entityId?: string;
  httpMethod?: string;
  path?: string;
  ipAddress?: string;
  details?: string;
  createdAt: string;
}

export interface NameValue {
  name: string;
  value: number;
}

export interface MonthlyPoint {
  period: string;
  cases: number;
  serious: number;
}

export interface RecentCase {
  id: string;
  caseNumber: string;
  drugName: string;
  status: string;
  severity: string;
  createdAt: string;
}

export interface Dashboard {
  totalDrugs: number;
  activeDrugs: number;
  totalCases: number;
  openCases: number;
  seriousCases: number;
  totalBatches: number;
  expiredBatches: number;
  recalledBatches: number;
  totalSignals: number;
  openSignals: number;
  aiGeneratedSignals: number;
  validatedInteractions: number;
  reportsPending: number;
  avgCaseProcessingDays: number;
  severityDistribution: NameValue[];
  statusDistribution: NameValue[];
  outcomeDistribution: NameValue[];
  batchQuality: NameValue[];
  signalStatus: NameValue[];
  monthlyTrend: MonthlyPoint[];
  topDrugs: { drugId: string; name: string; cases: number }[];
  topReactions: NameValue[];
  manufacturerCases: { name: string; cases: number }[];
  recentCases: RecentCase[];
  dataNote: string;
  aiDisclaimer: string;
}

