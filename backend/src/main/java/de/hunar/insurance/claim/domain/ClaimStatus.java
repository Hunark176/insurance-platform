package de.hunar.insurance.claim.domain;

public enum ClaimStatus {
    RECEIVED,      // Schadenmeldung eingegangen
    IN_REVIEW,     // Sachbearbeiter prüft
    APPROVED,      // Genehmigt (nicht ACCEPTED)
    REJECTED       // Abgelehnt (nicht DECLINED)
}
