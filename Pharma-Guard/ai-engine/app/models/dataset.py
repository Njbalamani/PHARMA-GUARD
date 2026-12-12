"""Synthetic, deterministic adverse-event text dataset.

This dataset is generated for engineering validation of the classification
pipeline. It is NOT clinical evidence and must not be used for patient care.
"""
from __future__ import annotations

import random

import pandas as pd

REACTION_CLASSES = [
    "dermatologic",
    "gastrointestinal",
    "hepatic",
    "cardiac",
    "neurologic",
    "hematologic",
    "respiratory",
    "renal",
    "psychiatric",
    "endocrine",
]

TEMPLATES: dict[str, list[str]] = {
    "dermatologic": [
        "Patient developed a widespread pruritic maculopapular rash on the trunk and limbs after starting the suspected medicine.",
        "Diffuse urticaria with angioedema of the lips and eyelids appeared within hours of the dose.",
        "Severe Stevens-Johnson-like skin peeling and mucosal erosions were reported, requiring urgent dermatology review.",
        "Erythematous rash with blistering and itching on both forearms; suspect drug was discontinued.",
        "Facial swelling, hives and skin redness developed two days after treatment initiation.",
        "Generalized exfoliative dermatitis with desquamation was observed during the second week of therapy.",
    ],
    "gastrointestinal": [
        "Patient experienced severe nausea, vomiting and abdominal cramping after taking the medication.",
        "Persistent watery diarrhea with dehydration and electrolyte imbalance was reported.",
        "Epigastric pain, dyspepsia and reflux symptoms worsened after the new prescription.",
        "Bloody stools and abdominal pain raised concern for drug-induced colitis.",
        "Recurrent vomiting and loss of appetite led to weight loss over two weeks.",
        "Patient reported bloating, constipation and severe abdominal discomfort following the dose.",
    ],
    "hepatic": [
        "Elevated ALT and AST with jaundice suggested drug-induced liver injury.",
        "Patient developed dark urine, right upper quadrant pain and raised bilirubin levels.",
        "Liver enzyme elevation with fatigue and nausea was noted on routine monitoring.",
        "Acute hepatitis-like picture with hepatomegaly after starting the suspected medicine.",
        "Cholestatic jaundice and pruritus with markedly abnormal liver function tests.",
        "Rising transaminases and coagulopathy required discontinuation of the drug.",
    ],
    "cardiac": [
        "Patient developed palpitations and atrial fibrillation with a rapid ventricular response.",
        "Chest pain with ST-segment changes and elevated troponin suggested myocardial injury.",
        "QT prolongation on ECG raised the risk of ventricular arrhythmia.",
        "New-onset heart failure with dyspnea and peripheral edema was reported.",
        "Severe hypotension and bradycardia occurred after the first dose.",
        "Ventricular tachycardia and syncope required emergency cardioversion.",
    ],
    "neurologic": [
        "Patient reported severe headache, dizziness and blurred vision after the dose.",
        "Generalized tonic-clonic seizure occurred with no prior epilepsy history.",
        "Peripheral neuropathy with tingling and numbness in both feet developed gradually.",
        "Confusion, ataxia and slurred speech were noted during treatment.",
        "Recurrent migraine-like headaches and photophobia started after the new medicine.",
        "Focal weakness and tremor raised concern for a drug-related neurologic event.",
    ],
    "hematologic": [
        "Severe neutropenia and fever required urgent assessment and antibiotic therapy.",
        "Patient developed thrombocytopenia with petechiae and gum bleeding.",
        "Hemoglobin dropped sharply with evidence of hemolytic anemia.",
        "Pancytopenia was detected on complete blood count during therapy.",
        "Prolonged INR and easy bruising suggested a bleeding disorder.",
        "Eosinophilia and lymphadenopathy were observed after drug exposure.",
    ],
    "respiratory": [
        "Patient developed acute dyspnea, wheezing and hypoxemia after the infusion.",
        "Non-productive cough and progressive shortness of breath were reported.",
        "Bronchospasm and chest tightness required nebulized bronchodilators.",
        "Bilateral pulmonary infiltrates raised concern for drug-induced pneumonitis.",
        "Pleural effusion with reduced oxygen saturation developed during treatment.",
        "Respiratory distress and stridor occurred shortly after the dose.",
    ],
    "renal": [
        "Acute kidney injury with rising creatinine and reduced urine output was reported.",
        "Patient developed proteinuria and edema consistent with renal impairment.",
        "Oliguria and electrolyte disturbance required fluid and electrolyte management.",
        "Interstitial nephritis was suspected after new-onset renal dysfunction.",
        "Marked creatinine increase led to discontinuation of the suspected medicine.",
        "Hematuria and flank pain raised concern for drug-related renal injury.",
    ],
    "psychiatric": [
        "Patient experienced severe anxiety, agitation and insomnia after starting the medicine.",
        "New-onset depressive symptoms and suicidal ideation required urgent psychiatric review.",
        "Acute confusion and hallucinations were reported by the family.",
        "Mood swings, irritability and emotional lability developed during treatment.",
        "Panic attacks and restlessness occurred within days of the dose change.",
        "Psychotic symptoms with paranoia emerged after the medication was initiated.",
    ],
    "endocrine": [
        "Patient developed hyperglycemia and increased thirst after the new prescription.",
        "Thyroid function abnormalities with fatigue and weight change were detected.",
        "Adrenal insufficiency was suspected due to hypotension and hyponatremia.",
        "Gynecomastia and breast tenderness were reported during therapy.",
        "Persistent hypoglycemia episodes required glucose monitoring and dose review.",
        "Menstrual irregularities and hormonal imbalance were noted after treatment.",
    ],
}

PREFIXES = [
    "Case narrative:",
    "Follow-up safety report:",
    "Spontaneous report:",
    "Hospital discharge summary excerpt:",
    "Consumer-reported event:",
    "Clinical note excerpt:",
]

SUFFIXES = [
    "The reporter assessed the event as serious.",
    "The suspected medicine was discontinued and symptoms improved.",
    "Concomitant medications were reviewed by the clinician.",
    "Laboratory monitoring was recommended.",
    "The patient was hospitalized for observation.",
    "Outcome is currently reported as recovering.",
    "No alternative cause was identified at the time of reporting.",
    "The case was forwarded for pharmacovigilance review.",
]


def generate_dataset(n_per_class: int = 90, seed: int = 42) -> pd.DataFrame:
    rng = random.Random(seed)
    rows: list[dict[str, str]] = []
    for label in REACTION_CLASSES:
        templates = TEMPLATES[label]
        for i in range(n_per_class):
            core = templates[i % len(templates)]
            prefix = rng.choice(PREFIXES)
            suffix = rng.choice(SUFFIXES)
            text = f"{prefix} {core} {suffix}"
            if rng.random() < 0.35:
                text += " " + rng.choice(templates)
            if rng.random() < 0.25:
                other_classes = [c for c in REACTION_CLASSES if c != label]
                distractor_class = rng.choice(other_classes)
                text += " Concurrently reported: " + rng.choice(TEMPLATES[distractor_class])
            rows.append({"text": text, "label": label})
    rng.shuffle(rows)
    return pd.DataFrame(rows)


def write_dataset(path, n_per_class: int = 90, seed: int = 42) -> pd.DataFrame:
    df = generate_dataset(n_per_class=n_per_class, seed=seed)
    path.parent.mkdir(parents=True, exist_ok=True)
    df.to_csv(path, index=False)
    return df
