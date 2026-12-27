# ADR 0010: Schadenart gegen das Produkt prüfen

- **Status:** Angenommen
- **Entschieden am:** 23. Dezember 2026
- **Geltungsbereich:** Module `product`, `policy`, `claim`, Migration `V21`

## Kontext

Bisher prüfte `ClaimService.createClaim` Kunde, Schadendatum und Betrag, aber nicht,
ob die Schadenart zum Produkt passt. Ein `AUTO`-Schaden auf eine private
Haftpflicht wurde angenommen und konnte ausgezahlt werden.

## Entscheidung

- Jedes Produkt legt fest, welche Schadenarten es deckt (mindestens eine). Das
  Demosortiment: `AUTO-KOMFORT` AUTO, `HAUSRAT-PLUS` HOME, `PRIVAT-HAFTPFLICHT`
  LIABILITY, `RISIKO-LEBEN` LIFE, `DEMO-COMPREHENSIVE` AUTO, HOME und LIABILITY.
- Die Schadenarten stehen in zwei Tabellen: `product_claim_types` und
  `policy_claim_types`. Eine einzelne Spalte reicht nicht, weil ein Produkt mehrere
  Arten decken kann.
- Wie Deckungssumme und Jahreshöchstleistung ([ADR 0005](0005-deckungsregeln.md))
  werden die Schadenarten bei der Ausstellung in die Police kopiert. Spätere
  Produktänderungen ändern bestehende Verträge nicht.
- `ClaimType` liegt in `shared::domain`. `product` darf nicht von `claim` abhängen,
  `claim` darf `product` nicht kennen; das Modul `claim` erfährt die gedeckten Arten
  über `PolicySnapshot.coveredClaimTypes`.
- Die Prüfung läuft in `ClaimService` an zwei Stellen: beim Melden (nach der
  Eigentumsprüfung) und bei der Genehmigung. Eine nicht gedeckte Art führt zu
  einer `DomainException` (HTTP 422). Eine Ablehnung des Claims bleibt immer möglich.
- `V21` weist den bekannten Demoprodukten ihre Arten zu. Alle anderen Produkte
  decken zunächst alle vier Arten, damit keine bestehende Police oder Schadenmeldung
  unbrauchbar wird. Vorhandene Policen übernehmen die Arten ihres Produkts.
- `POST /api/products` verlangt `claimTypes` (nicht leer). Das ist eine
  Änderung der API. `PolicyResponse` und `ProductResponse` enthalten `claimTypes`.
- Die Oberfläche bietet im Dialog „Schaden melden“ nur die Arten der gewählten
  Police an.

## Konsequenzen

- Bereits gemeldete Claims mit unpassender Art bleiben lesbar, lassen sich aber
  nicht mehr genehmigen. Sie können abgelehnt werden.
- Die Listen von Policen und Produkten laden die Schadenarten mit je einer
  zusätzlichen Abfrage (`@Fetch(SUBSELECT)`), unabhängig von der Seitengröße.
- Wer ein bestehendes Produkt um eine Schadenart erweitert, ändert damit nur neue
  Policen; für bestehende Policen wäre eine eigene Migration nötig.
- Über die API lassen sich die Arten eines bestehenden Produkts noch nicht ändern.
