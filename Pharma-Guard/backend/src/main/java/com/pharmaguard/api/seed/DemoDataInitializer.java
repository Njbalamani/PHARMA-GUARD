package com.pharmaguard.api.seed;

import com.pharmaguard.api.domain.ActiveIngredient;
import com.pharmaguard.api.domain.AdverseEvent;
import com.pharmaguard.api.domain.AgeGroup;
import com.pharmaguard.api.domain.BatchMovement;
import com.pharmaguard.api.domain.BatchStatus;
import com.pharmaguard.api.domain.CaseOutcome;
import com.pharmaguard.api.domain.CaseReview;
import com.pharmaguard.api.domain.CaseStatus;
import com.pharmaguard.api.domain.Causality;
import com.pharmaguard.api.domain.Drug;
import com.pharmaguard.api.domain.DrugBatch;
import com.pharmaguard.api.domain.DrugClassification;
import com.pharmaguard.api.domain.DrugInteraction;
import com.pharmaguard.api.domain.DrugManufacturer;
import com.pharmaguard.api.domain.DrugStatus;
import com.pharmaguard.api.domain.InspectionResult;
import com.pharmaguard.api.domain.InteractionSeverity;
import com.pharmaguard.api.domain.MovementType;
import com.pharmaguard.api.domain.PatientReference;
import com.pharmaguard.api.domain.QualityInspection;
import com.pharmaguard.api.domain.RecallClassification;
import com.pharmaguard.api.domain.RecallRecord;
import com.pharmaguard.api.domain.RecallStatus;
import com.pharmaguard.api.domain.RegulatoryReport;
import com.pharmaguard.api.domain.ReportStatus;
import com.pharmaguard.api.domain.ReportType;
import com.pharmaguard.api.domain.Reporter;
import com.pharmaguard.api.domain.ReporterType;
import com.pharmaguard.api.domain.ReviewDecision;
import com.pharmaguard.api.domain.Role;
import com.pharmaguard.api.domain.SafetyAssessment;
import com.pharmaguard.api.domain.SafetyCase;
import com.pharmaguard.api.domain.SafetySignal;
import com.pharmaguard.api.domain.Seriousness;
import com.pharmaguard.api.domain.Severity;
import com.pharmaguard.api.domain.Sex;
import com.pharmaguard.api.domain.SignalStatus;
import com.pharmaguard.api.repo.ActiveIngredientRepository;
import com.pharmaguard.api.repo.AdverseEventRepository;
import com.pharmaguard.api.repo.BatchMovementRepository;
import com.pharmaguard.api.repo.CaseReviewRepository;
import com.pharmaguard.api.repo.DrugBatchRepository;
import com.pharmaguard.api.repo.DrugInteractionRepository;
import com.pharmaguard.api.repo.DrugManufacturerRepository;
import com.pharmaguard.api.repo.DrugRepository;
import com.pharmaguard.api.repo.PatientReferenceRepository;
import com.pharmaguard.api.repo.QualityInspectionRepository;
import com.pharmaguard.api.repo.RecallRecordRepository;
import com.pharmaguard.api.repo.RegulatoryReportRepository;
import com.pharmaguard.api.repo.ReporterRepository;
import com.pharmaguard.api.repo.SafetyAssessmentRepository;
import com.pharmaguard.api.repo.SafetyCaseRepository;
import com.pharmaguard.api.repo.SafetySignalRepository;
import com.pharmaguard.api.security.AppUser;
import com.pharmaguard.api.security.AppUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Seeds clearly-labelled synthetic demonstration records.
 * No clinical evidence, real patient data or validated interaction dataset is included.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "pharmaguard.seed-demo-data", havingValue = "true", matchIfMissing = true)
public class DemoDataInitializer implements CommandLineRunner {

    private static final String DEMO_PASSWORD = "PharmaGuard#2026";

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DrugManufacturerRepository manufacturerRepository;
    private final ActiveIngredientRepository ingredientRepository;
    private final DrugRepository drugRepository;
    private final DrugBatchRepository batchRepository;
    private final BatchMovementRepository movementRepository;
    private final QualityInspectionRepository inspectionRepository;
    private final RecallRecordRepository recallRepository;
    private final ReporterRepository reporterRepository;
    private final PatientReferenceRepository patientRepository;
    private final SafetyCaseRepository caseRepository;
    private final AdverseEventRepository eventRepository;
    private final SafetyAssessmentRepository assessmentRepository;
    private final CaseReviewRepository reviewRepository;
    private final SafetySignalRepository signalRepository;
    private final RegulatoryReportRepository reportRepository;
    private final DrugInteractionRepository interactionRepository;

    @Override
    @Transactional
    public void run(String... args) {
        seedUsers();
        if (drugRepository.count() > 0) {
            log.info("PharmaGuard reference data already present; demo seed skipped");
            return;
        }
        seedDemoData();
        log.info("Seeded synthetic PharmaGuard demonstration data (not clinical evidence)");
    }

    private void seedUsers() {
        createUserIfMissing("admin", "Avery Stone", "admin@pharmaguard.demo", Role.ADMIN);
        createUserIfMissing("pv.specialist", "Dr. Lena Ortiz", "pv.specialist@pharmaguard.demo", Role.PV_SPECIALIST);
        createUserIfMissing("quality.officer", "Marek Nowak", "quality.officer@pharmaguard.demo", Role.QUALITY_OFFICER);
        createUserIfMissing("researcher", "Dr. Priya Raman", "researcher@pharmaguard.demo", Role.RESEARCHER);
        createUserIfMissing("auditor", "Jonah Meyer", "auditor@pharmaguard.demo", Role.AUDITOR);
    }

    private void createUserIfMissing(String username, String fullName, String email, Role role) {
        if (userRepository.existsByUsername(username)) {
            return;
        }
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setRole(role);
        user.setPasswordHash(passwordEncoder.encode(DEMO_PASSWORD));
        user.setEnabled(true);
        userRepository.save(user);
    }

    private void seedDemoData() {
        DrugManufacturer helix = manufacturer("HelixCare Manufacturing Ltd. (demo)", "Netherlands", "DEMO-LIC-100");
        DrugManufacturer northBridge = manufacturer("NorthBridge Pharma Works (demo)", "Germany", "DEMO-LIC-200");
        DrugManufacturer aster = manufacturer("Aster Formulations (demo)", "Spain", "DEMO-LIC-300");

        ActiveIngredient cardioquel = ingredient("Exemplastat (demo compound)", "DEMO-CAS-0001", "Fictional ingredient used only for demonstration.");
        ActiveIngredient neurovant = ingredient("Nervatide (demo compound)", "DEMO-CAS-0002", "Fictional ingredient used only for demonstration.");
        ActiveIngredient gastrozol = ingredient("Gastromine (demo compound)", "DEMO-CAS-0003", "Fictional ingredient used only for demonstration.");
        ActiveIngredient dermacalm = ingredient("Dermagen (demo compound)", "DEMO-CAS-0004", "Fictional ingredient used only for demonstration.");
        ActiveIngredient renofin = ingredient("Renocalm (demo compound)", "DEMO-CAS-0005", "Fictional ingredient used only for demonstration.");
        ActiveIngredient immunovar = ingredient("Immunovex (demo compound)", "DEMO-CAS-0006", "Fictional ingredient used only for demonstration.");

        Drug cardioquelDrug = drug("DEMO-CAR-001", "Cardioquel (demo)", "Cardioquel", cardioquel,
                "Cardiovascular", DrugClassification.PRESCRIPTION, DrugStatus.ACTIVE, helix);
        Drug neurovantDrug = drug("DEMO-NEU-002", "Neurovant (demo)", "Neurovant", neurovant,
                "Neurology", DrugClassification.PRESCRIPTION, DrugStatus.ACTIVE, northBridge);
        Drug gastrozolDrug = drug("DEMO-GAS-003", "Gastrozol (demo)", "Gastrozol", gastrozol,
                "Gastroenterology", DrugClassification.PRESCRIPTION, DrugStatus.ACTIVE, aster);
        Drug dermacalmDrug = drug("DEMO-DER-004", "Dermacalm (demo)", "Dermacalm", dermacalm,
                "Dermatology", DrugClassification.OVER_THE_COUNTER, DrugStatus.ACTIVE, helix);
        Drug renofinDrug = drug("DEMO-REN-005", "Renofin (demo)", "Renofin", renofin,
                "Nephrology", DrugClassification.PRESCRIPTION, DrugStatus.ACTIVE, northBridge);
        Drug immunovarDrug = drug("DEMO-IMM-006", "Immunovar (demo)", "Immunovar", immunovar,
                "Immunology", DrugClassification.BIOLOGIC, DrugStatus.SUSPENDED, aster);

        DrugBatch cardioquelBatch1 = batch(cardioquelDrug, "DEMO-B-CQ-001", LocalDate.now().minusMonths(8),
                LocalDate.now().plusMonths(16), 12000, 7800, BatchStatus.DISTRIBUTED, "NorthBridge Site A");
        DrugBatch cardioquelBatch2 = batch(cardioquelDrug, "DEMO-B-CQ-002", LocalDate.now().minusMonths(3),
                LocalDate.now().plusMonths(21), 9000, 9000, BatchStatus.IN_STORAGE, "HelixCare Site B");
        DrugBatch neurovantBatch = batch(neurovantDrug, "DEMO-B-NV-001", LocalDate.now().minusMonths(10),
                LocalDate.now().plusMonths(14), 7000, 4200, BatchStatus.DISTRIBUTED, "Aster Site C");
        DrugBatch gastrozolBatch = batch(gastrozolDrug, "DEMO-B-GZ-001", LocalDate.now().minusMonths(30),
                LocalDate.now().minusMonths(2), 5000, 600, BatchStatus.EXPIRED, "Aster Site D");
        DrugBatch immunovarBatch = batch(immunovarDrug, "DEMO-B-IV-001", LocalDate.now().minusMonths(6),
                LocalDate.now().plusMonths(12), 3000, 1500, BatchStatus.RECALLED, "NorthBridge Site E");

        movement(cardioquelBatch1, MovementType.STORAGE, "HelixCare warehouse", "Demo custodian", 12000,
                LocalDate.now().minusMonths(8));
        movement(cardioquelBatch1, MovementType.DISTRIBUTION, "Regional distributor (demo)", "Demo distributor", 4200,
                LocalDate.now().minusMonths(6));
        movement(cardioquelBatch2, MovementType.STORAGE, "HelixCare warehouse", "Demo custodian", 9000,
                LocalDate.now().minusMonths(3));
        movement(neurovantBatch, MovementType.STORAGE, "Aster warehouse", "Demo custodian", 7000,
                LocalDate.now().minusMonths(10));
        movement(neurovantBatch, MovementType.DISTRIBUTION, "Hospital network (demo)", "Demo distributor", 2800,
                LocalDate.now().minusMonths(7));
        movement(immunovarBatch, MovementType.STORAGE, "NorthBridge cold room", "Demo custodian", 3000,
                LocalDate.now().minusMonths(6));

        inspection(cardioquelBatch1, LocalDate.now().minusMonths(7), "Demo inspector A", InspectionResult.PASS,
                "Appearance, assay, dissolution (synthetic demo parameters)");
        inspection(cardioquelBatch2, LocalDate.now().minusMonths(2), "Demo inspector B", InspectionResult.PASS,
                "Appearance, assay (synthetic demo parameters)");
        inspection(neurovantBatch, LocalDate.now().minusMonths(9), "Demo inspector C", InspectionResult.CONDITIONAL,
                "Packaging observation recorded for demonstration");
        inspection(immunovarBatch, LocalDate.now().minusMonths(5), "Demo inspector D", InspectionResult.FAIL,
                "Demonstration failure record; not a real quality event");

        recall(immunovarBatch, "DEMO recall workflow sample - not a real product recall", RecallClassification.CLASS_II,
                LocalDate.now().minusMonths(1), 1500);

        interactionPlaceholder(cardioquelDrug, neurovantDrug);

        Reporter physician = reporter("Dr. Demo Reporter", ReporterType.PHYSICIAN, "Demo General Hospital");
        Reporter pharmacist = reporter("Demo Pharmacist", ReporterType.PHARMACIST, "Demo Community Pharmacy");
        Reporter consumer = reporter("Demo Consumer", ReporterType.CONSUMER, null);

        PatientReference patient1 = patient(AgeGroup.ELDERLY, Sex.FEMALE, 68.0, "Demo history: hypertension (synthetic)");
        PatientReference patient2 = patient(AgeGroup.ADULT, Sex.MALE, 54.0, "Demo history: none recorded (synthetic)");
        PatientReference patient3 = patient(AgeGroup.PEDIATRIC, Sex.FEMALE, 22.0, "Demo history: asthma (synthetic)");
        PatientReference patient4 = patient(AgeGroup.ADULT, Sex.MALE, 61.0, "Demo history: diabetes (synthetic)");
        PatientReference patient5 = patient(AgeGroup.ELDERLY, Sex.FEMALE, 72.0, "Demo history: renal impairment (synthetic)");
        PatientReference patient6 = patient(AgeGroup.ADULT, Sex.FEMALE, 47.0, "Demo history: autoimmune condition (synthetic)");

        SafetyCase case1 = safetyCase("PG-2026-00001", cardioquelDrug, physician, patient1,
                LocalDate.now().minusMonths(5), Seriousness.SERIOUS, Severity.MODERATE, CaseOutcome.RECOVERING,
                CaseStatus.UNDER_REVIEW, "Spontaneous",
                "Demo narrative: an elderly patient reported new-onset nausea and elevated liver enzymes "
                        + "two weeks after starting the demo product. The product was stopped and monitoring was arranged. "
                        + "This synthetic narrative is for workflow demonstration only.");
        adverseEvent(case1, "Elevated liver enzymes", Severity.MODERATE, Seriousness.SERIOUS,
                LocalDate.now().minusMonths(5).plusDays(2), CaseOutcome.RECOVERING, Causality.POSSIBLE,
                "Demo product discontinued");

        SafetyCase case2 = safetyCase("PG-2026-00002", neurovantDrug, pharmacist, patient2,
                LocalDate.now().minusMonths(4), Seriousness.SERIOUS, Severity.SEVERE, CaseOutcome.NOT_RECOVERED,
                CaseStatus.SUBMITTED, "Spontaneous",
                "Demo narrative: a patient reported severe dizziness and unsteady gait shortly after a dose change. "
                        + "The demo product was paused and clinical review was requested. Synthetic demonstration text.");
        adverseEvent(case2, "Dizziness", Severity.SEVERE, Seriousness.SERIOUS,
                LocalDate.now().minusMonths(4).plusDays(1), CaseOutcome.NOT_RECOVERED, Causality.POSSIBLE,
                "Dose paused");

        SafetyCase case3 = safetyCase("PG-2026-00003", gastrozolDrug, consumer, patient3,
                LocalDate.now().minusMonths(3), Seriousness.NON_SERIOUS, Severity.MILD, CaseOutcome.RECOVERED,
                CaseStatus.CLOSED, "Consumer",
                "Demo narrative: mild stomach discomfort after the demo product; symptoms resolved without treatment. "
                        + "Synthetic demonstration text; not a medical conclusion.");
        case3.setClosedDate(LocalDate.now().minusMonths(2));
        caseRepository.save(case3);
        adverseEvent(case3, "Abdominal discomfort", Severity.MILD, Seriousness.NON_SERIOUS,
                LocalDate.now().minusMonths(3).plusDays(1), CaseOutcome.RECOVERED, Causality.UNLIKELY,
                "No action recorded");
        assessment(case3, "CAUSALITY", "Unlikely", "Temporal and clinical details are limited; demo record only.", "pv.specialist");
        review(case3, "pv.specialist", ReviewDecision.APPROVED, "CLINICAL_REVIEW", "Demo approval for workflow display");
        review(case3, "pv.specialist", ReviewDecision.APPROVED, "CLOSURE", "Demo case closed");

        SafetyCase case4 = safetyCase("PG-2026-00004", dermacalmDrug, physician, patient4,
                LocalDate.now().minusMonths(2), Seriousness.SERIOUS, Severity.SEVERE, CaseOutcome.RECOVERING,
                CaseStatus.NEEDS_INFO, "Spontaneous",
                "Demo narrative: a patient reported a widespread itchy rash after using the demo product. "
                        + "Additional photographs and follow-up information were requested. Synthetic demonstration text.");
        adverseEvent(case4, "Widespread rash", Severity.SEVERE, Seriousness.SERIOUS,
                LocalDate.now().minusMonths(2).plusDays(4), CaseOutcome.RECOVERING, Causality.PROBABLE,
                "Demo product withheld");

        SafetyCase case5 = safetyCase("PG-2026-00005", renofinDrug, physician, patient5,
                LocalDate.now().minusMonths(1), Seriousness.SERIOUS, Severity.LIFE_THREATENING, CaseOutcome.RECOVERING,
                CaseStatus.UNDER_REVIEW, "Spontaneous",
                "Demo narrative: an elderly patient with renal impairment was reported with reduced urine output. "
                        + "The demo product was stopped and supportive care was provided. Synthetic demonstration text.");
        adverseEvent(case5, "Reduced urine output", Severity.LIFE_THREATENING, Seriousness.SERIOUS,
                LocalDate.now().minusMonths(1).plusDays(2), CaseOutcome.RECOVERING, Causality.POSSIBLE,
                "Demo product stopped");
        assessment(case5, "SERIOUSNESS", "Serious", "Hospital-level monitoring was reported in the synthetic narrative.", "pv.specialist");

        SafetyCase case6 = safetyCase("PG-2026-00006", immunovarDrug, physician, patient6,
                LocalDate.now().minusDays(20), Seriousness.SERIOUS, Severity.MODERATE, CaseOutcome.RECOVERING,
                CaseStatus.APPROVED, "Spontaneous",
                "Demo narrative: a patient reported a mild infusion-related reaction with the demo product. "
                        + "The infusion was interrupted and restarted after review. Synthetic demonstration text.");
        adverseEvent(case6, "Infusion-related reaction", Severity.MODERATE, Seriousness.SERIOUS,
                LocalDate.now().minusDays(19), CaseOutcome.RECOVERING, Causality.PROBABLE,
                "Infusion interrupted");
        review(case6, "pv.specialist", ReviewDecision.APPROVED, "CLINICAL_REVIEW", "Demo approval for workflow display");

        signal(cardioquelDrug, "SIG-DEMO-0001", "Demo workflow sample - hepatic monitoring review",
                "Workflow demonstration only. No statistical result is stored; run AI screening with supplied aggregate counts.",
                SignalStatus.UNDER_REVIEW, false);
        signal(neurovantDrug, "SIG-DEMO-0002", "Demo workflow sample - dizziness follow-up review",
                "Workflow demonstration only. This is not a validated safety signal and contains no computed statistics.",
                SignalStatus.NEW, false);

        report(case1, "RR-DEMO-0001", ReportType.ICSR, ReportStatus.DRAFT, "Demo Regulatory Authority",
                LocalDate.now().plusDays(20));
        report(case6, "RR-DEMO-0002", ReportType.ICSR, ReportStatus.UNDER_REVIEW, "Demo Regulatory Authority",
                LocalDate.now().plusDays(10));
        report(case3, "RR-DEMO-0003", ReportType.ICSR, ReportStatus.APPROVED, "Demo Regulatory Authority",
                LocalDate.now().plusDays(5));

        log.info("Demo users: admin, pv.specialist, quality.officer, researcher, auditor / password {} (change before any real deployment)",
                DEMO_PASSWORD);
    }

    private DrugManufacturer manufacturer(String name, String country, String license) {
        DrugManufacturer manufacturer = new DrugManufacturer();
        manufacturer.setName(name);
        manufacturer.setCountry(country);
        manufacturer.setLicenseNumber(license);
        manufacturer.setContactEmail("demo@manufacturer.invalid");
        manufacturer.setNotes("Synthetic demonstration manufacturer.");
        return manufacturerRepository.save(manufacturer);
    }

    private ActiveIngredient ingredient(String name, String cas, String description) {
        ActiveIngredient ingredient = new ActiveIngredient();
        ingredient.setName(name);
        ingredient.setCasNumber(cas);
        ingredient.setDescription(description);
        ingredient.setTypicalStrength("Demo strength");
        return ingredientRepository.save(ingredient);
    }

    private Drug drug(String code, String name, String brand, ActiveIngredient ingredient, String category,
                      DrugClassification classification, DrugStatus status, DrugManufacturer manufacturer) {
        Drug drug = new Drug();
        drug.setDrugCode(code);
        drug.setName(name);
        drug.setBrandName(brand);
        drug.setGenericName(name);
        drug.setTherapeuticCategory(category);
        drug.setClassification(classification);
        drug.setStatus(status);
        drug.setDosageForm("Demo tablet");
        drug.setStrength("Demo 10 mg");
        drug.setRoute("Oral");
        drug.setApprovalNumber("DEMO-APPROVAL-" + code);
        drug.setApprovalDate(LocalDate.now().minusYears(2));
        drug.setDescription("Synthetic demonstration product. Not a real medicinal product and not clinical evidence.");
        drug.setSafetyInformation("Demonstration safety text only. No clinical claims are made.");
        drug.setStorageConditions("Store at controlled room temperature (demo).");
        drug.setManufacturer(manufacturer);
        drug.setCreatedBy("system");
        Set<ActiveIngredient> ingredients = new LinkedHashSet<>(List.of(ingredient));
        drug.setActiveIngredients(ingredients);
        return drugRepository.save(drug);
    }

    private DrugBatch batch(Drug drug, String number, LocalDate manufactured, LocalDate expiry,
                            int quantity, int available, BatchStatus status, String site) {
        DrugBatch batch = new DrugBatch();
        batch.setDrug(drug);
        batch.setBatchNumber(number);
        batch.setManufacturingDate(manufactured);
        batch.setExpiryDate(expiry);
        batch.setQuantityManufactured(quantity);
        batch.setQuantityAvailable(available);
        batch.setStatus(status);
        batch.setManufacturingSite(site);
        batch.setStorageLocation(site + " - demo storage");
        batch.setReleaseDate(manufactured.plusDays(14));
        batch.setNotes("Synthetic demonstration batch.");
        return batchRepository.save(batch);
    }

    private void movement(DrugBatch batch, MovementType type, String location, String custodian,
                          int quantity, LocalDate date) {
        BatchMovement movement = new BatchMovement();
        movement.setBatch(batch);
        movement.setMovementType(type);
        movement.setLocation(location);
        movement.setCustodian(custodian);
        movement.setQuantity(quantity);
        movement.setOccurredAt(date.atStartOfDay().toInstant(ZoneOffset.UTC));
        movement.setNotes("Synthetic demonstration movement.");
        movementRepository.save(movement);
    }

    private void inspection(DrugBatch batch, LocalDate date, String inspector, InspectionResult result, String parameters) {
        QualityInspection inspection = new QualityInspection();
        inspection.setBatch(batch);
        inspection.setInspectionDate(date);
        inspection.setInspectorName(inspector);
        inspection.setResult(result);
        inspection.setParameters(parameters);
        inspection.setFindings(result == InspectionResult.PASS
                ? "Demonstration inspection passed; no real quality conclusion."
                : "Synthetic demonstration finding only.");
        inspection.setCorrectiveAction(result == InspectionResult.PASS ? null : "Demo corrective action recorded.");
        inspectionRepository.save(inspection);
    }

    private void recall(DrugBatch batch, String reason, RecallClassification classification,
                        LocalDate initiated, int affected) {
        RecallRecord recall = new RecallRecord();
        recall.setBatch(batch);
        recall.setRecallNumber("RC-DEMO-0001");
        recall.setReason(reason);
        recall.setClassification(classification);
        recall.setStatus(RecallStatus.INITIATED);
        recall.setInitiatedAt(initiated);
        recall.setQuantityAffected(affected);
        recall.setQuantityRecovered(0);
        recall.setRegulatoryBody("Demo Regulatory Authority");
        recall.setNotes("Synthetic recall workflow sample. No real product is affected.");
        recallRepository.save(recall);
    }

    private void interactionPlaceholder(Drug drugA, Drug drugB) {
        DrugInteraction interaction = new DrugInteraction();
        interaction.setDrugA(drugA);
        interaction.setDrugB(drugB);
        interaction.setSeverity(InteractionSeverity.UNKNOWN);
        interaction.setSourceDataset("DEMO-PLACEHOLDER (no clinical dataset imported)");
        interaction.setSourceReference("No reference imported");
        interaction.setEvidenceSummary("Placeholder demonstrating the incomplete-information warning path. "
                + "No interaction evidence is asserted. Import a validated reference dataset before use.");
        interaction.setValidated(false);
        interactionRepository.save(interaction);
    }

    private Reporter reporter(String name, ReporterType type, String organization) {
        Reporter reporter = new Reporter();
        reporter.setName(name);
        reporter.setReporterType(type);
        reporter.setOrganization(organization);
        reporter.setCountry("Demo country");
        reporter.setEmail("demo.reporter@example.invalid");
        reporter.setPhone("+00-000-0000");
        reporter.setConsentToContact(false);
        return reporterRepository.save(reporter);
    }

    private PatientReference patient(AgeGroup ageGroup, Sex sex, double weight, String history) {
        PatientReference patient = new PatientReference();
        patient.setPseudonymCode("PT-DEMO-" + java.util.UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        patient.setAgeGroup(ageGroup);
        patient.setSex(sex);
        patient.setWeightKg(weight);
        patient.setCountry("Demo country");
        patient.setMedicalHistory(history);
        patient.setConcomitantMedications("Demo concomitant medicines (synthetic)");
        patient.setNotes("Synthetic patient reference; no direct identifiers.");
        return patientRepository.save(patient);
    }

    private SafetyCase safetyCase(String number, Drug drug, Reporter reporter, PatientReference patient,
                                  LocalDate received, Seriousness seriousness, Severity severity,
                                  CaseOutcome outcome, CaseStatus status, String type, String narrative) {
        SafetyCase safetyCase = new SafetyCase();
        safetyCase.setCaseNumber(number);
        safetyCase.setDrug(drug);
        safetyCase.setReporter(reporter);
        safetyCase.setPatient(patient);
        safetyCase.setReceivedDate(received);
        safetyCase.setInitialReportDate(received);
        safetyCase.setSeriousness(seriousness);
        safetyCase.setSeverity(severity);
        safetyCase.setOutcome(outcome);
        safetyCase.setStatus(status);
        safetyCase.setCaseType(type);
        safetyCase.setNarrative(narrative);
        safetyCase.setAssignedTo("pv.specialist");
        if (status == CaseStatus.CLOSED) {
            safetyCase.setClosedDate(received.plusDays(21));
        }
        return caseRepository.save(safetyCase);
    }

    private void adverseEvent(SafetyCase safetyCase, String term, Severity severity, Seriousness seriousness,
                              LocalDate onset, CaseOutcome outcome, Causality causality, String action) {
        AdverseEvent event = new AdverseEvent();
        event.setEventTerm(term);
        event.setDescription("Synthetic demonstration event description.");
        event.setSeverity(severity);
        event.setSeriousness(seriousness);
        event.setOnsetDate(onset);
        event.setOutcome(outcome);
        event.setCausality(causality);
        event.setActionTaken(action);
        safetyCase.addAdverseEvent(event);
        caseRepository.save(safetyCase);
    }

    private void assessment(SafetyCase safetyCase, String type, String conclusion, String rationale, String actor) {
        SafetyAssessment assessment = new SafetyAssessment();
        assessment.setSafetyCase(safetyCase);
        assessment.setAssessmentType(type);
        assessment.setConclusion(conclusion);
        assessment.setRationale(rationale);
        assessment.setAssessedBy(actor);
        assessment.setAssessedAt(Instant.now());
        assessmentRepository.save(assessment);
    }

    private void review(SafetyCase safetyCase, String reviewer, ReviewDecision decision, String stage, String comments) {
        CaseReview review = new CaseReview();
        review.setSafetyCase(safetyCase);
        review.setReviewer(reviewer);
        review.setDecision(decision);
        review.setReviewStage(stage);
        review.setComments(comments);
        reviewRepository.save(review);
    }

    private void signal(Drug drug, String code, String title, String description, SignalStatus status, boolean ai) {
        SafetySignal signal = new SafetySignal();
        signal.setSignalCode(code);
        signal.setDrug(drug);
        signal.setTitle(title);
        signal.setDescription(description);
        signal.setSource("DEMO_WORKFLOW_SAMPLE");
        signal.setStatus(status);
        signal.setCaseCount(0);
        signal.setDetectedAt(Instant.now());
        signal.setExplanation("No statistical result stored. Use AI screening with actual aggregate counts. "
                + "This demo signal is not a validated safety finding.");
        signal.setAiGenerated(ai);
        signal.setNotes("Synthetic demonstration workflow record. Not a safety signal.");
        signalRepository.save(signal);
    }

    private void report(SafetyCase safetyCase, String number, ReportType type, ReportStatus status,
                        String authority, LocalDate dueDate) {
        RegulatoryReport report = new RegulatoryReport();
        report.setSafetyCase(safetyCase);
        report.setReportNumber(number);
        report.setReportType(type);
        report.setStatus(status);
        report.setRegulatoryAuthority(authority);
        report.setDueDate(dueDate);
        report.setContentSummary("Demo regulatory report draft assembled from structured case fields. "
                + "No causality or clinical conclusion is asserted. Not a regulatory approval.");
        report.setNotes("Synthetic demonstration report.");
        reportRepository.save(report);
    }
}
