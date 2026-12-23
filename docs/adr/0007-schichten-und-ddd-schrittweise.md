# ADR 0007: Clean-Architecture-Schichten und DDD schrittweise vertiefen

- **Status:** Angenommen
- **Entschieden am:** 4. Dezember 2026
- **Geltungsbereich:** Backend-Fachmodule

## Kontext

Die Modulgrenzen sind durch Spring Modulith geprüft. Innerhalb der Module kannten
die Application-Services jedoch die Request- und Response-Typen der HTTP-Schnittstelle
und die Mapper. Ein zweiter Eingangskanal (zum Beispiel Messaging oder Batch) hätte
sich damit an das API-Format binden müssen. Keine automatische Prüfung verhinderte
neue Abhängigkeiten in die falsche Richtung.

## Entscheidung

Die Abhängigkeiten innerhalb eines Moduls zeigen von außen nach innen:

```text
controller / dto / mapper  →  application  →  domain
```

- Application-Services nehmen eigene Eingabeobjekte entgegen (`…Command`) und liefern
  fachliche Ergebnisse. Sie kennen keine DTOs, Mapper oder Controller.
- Der Controller übersetzt mit dem Mapper zwischen HTTP-Format und Anwendungsschicht.
- `ArchitectureTest` (ArchUnit) prüft die Regeln für alle Module.
- [ADR 0003](0003-persistenzzugriff-im-domain-modul.md) gilt unverändert: JPA-Entities
  und Spring-Data-Repositories bleiben im `domain`-Paket. Das ist keine hexagonale
  Architektur.
- Ports und Adapter werden eingeführt, sobald ein externes System angebunden wird, und
  zunächst nur an dieser Grenze.

## Etappen

| Etappe | Inhalt | Stand |
| --- | --- | --- |
| 1 | Anwendungsschicht von `claim` vom API-Format trennen, ArchUnit-Regeln | umgesetzt |
| 2 | Dasselbe für `policy`, `billing`, `customer`, `product`, `underwriting`, `audit` | umgesetzt |
| 3 | Taktisches DDD: Wertobjekte, Fachlogik in Aggregaten, Domain-Events | begonnen |
| 4 | Strategisches DDD: Glossar, Context Map, Modultests mit `@ApplicationModuleTest` | offen |
| 5 | Fachliche Lücken: Schadenart gegen Produkt prüfen ([ADR 0010](0010-schadenart-gegen-produkt.md)), Underwriting-Regeln | begonnen |
| 6 | Betrieb und Sicherheit: Metriken, Tracing, OIDC statt Demo-Anmeldung | offen |
| 7 | Ports und Adapter für das erste externe System | bei Bedarf |

Die Reihenfolge ab Etappe 2 ist ein Plan, keine Zusage; fachliche Lücken können
vorgezogen werden.

## Etappe 3: Stand

- `policy`: Wertobjekte `CoveragePeriod` (Laufzeit) und `ProductTerms` (übernommene
  Produktbedingungen); `Policy.issue(…)` leitet die Jahreshöchstleistung selbst ab.
- Domain-Events veröffentlicht weiterhin der Application-Service: Die Events tragen den
  Audit-Kontext der Anfrage, den die Domäne nicht kennen soll.
- Offen: `claim` und `billing`.

## Konsequenzen

- Anwendungsfälle sind ohne HTTP-Typen und ohne Mapper-Mocks testbar.
- Pro Anwendungsfall entstehen zusätzliche kleine Typen und ein Übersetzungsschritt
  im Controller.
- Services liefern Entities oder Ergebnisobjekte mit Entities (`ClaimDetails`,
  `PolicyDetails`). Das Mapping geschieht außerhalb der Transaktion; bekommt eine
  Entity einmal nachgeladene Beziehungen, muss das Ergebnis vorher vollständig
  geladen oder in ein reines Wertobjekt überführt werden.
- Die Anwendungsschicht verwendet weiterhin Spring-Typen wie `Page`, `Pageable` und
  Transaktions- und Security-Klassen.
