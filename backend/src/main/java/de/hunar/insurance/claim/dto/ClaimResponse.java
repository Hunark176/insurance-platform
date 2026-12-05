package de.hunar.insurance.claim.dto;

import de.hunar.insurance.claim.domain.ClaimStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Antwortdaten eines Schadenfalls")
public record ClaimResponse(

        @Schema(
                description = "Eindeutige ID des Claims",
                example = "01943c5e-8f2a-7c3d-9b1e-4a6f2d8c5e71"
        )
        UUID id,

        UUID policyId,

        @Schema(
                description = "Kundennummer",
                example = "K12345"
        )
        String customerNumber,

        @Schema(
                description = "Anzeigename des Kunden",
                example = "Max Mustermann"
        )
        String customerName,

        @Schema(
                description = "Typ des Schadenfalls",
                example = "AUTO"
        )
        String claimType,

        @Schema(
                types = {"string", "null"},
                description = "Detaillierte Schadensbeschreibung",
                example = "Kratzer an der linken Fahrzeugtür"
        )
        String description,

        @Schema(
                description = "Geschätzter Schadenbetrag in Euro",
                example = "500.00"
        )
        BigDecimal amount,

        @Schema(
                description = "Aktueller Bearbeitungsstatus",
                example = "RECEIVED"
        )
        ClaimStatus status,

        @Schema(
                description = "Zeitpunkt der Erstellung",
                example = "2026-09-24T17:00:00Z"
        )
        Instant createdAt,

        @Schema(description = "Datum des Schadenereignisses", example = "2026-09-20")
        LocalDate occurredOn
) {
}