package com.pharmaguard.api.common;

public final class SafetyNotes {

    private SafetyNotes() {
    }

    public static final String AI_DISCLAIMER =
            "AI decision-support output only. Not a confirmed medical conclusion, diagnosis, causality finding or regulatory decision. Qualified human review is required.";

    public static final String DATA_NOTE =
            "Demonstration environment contains synthetic data. It is not clinical evidence and must not be used for patient care.";

    public static final String INTERACTION_DISCLAIMER =
            "Reference intelligence only. It is not treatment advice and must not be used to change therapy. Absence of a record does not confirm safety.";

    public static final String SIGNAL_NOTE =
            "Statistical hypotheses generated from supplied aggregate counts. Human validation and regulatory assessment are required.";
}
