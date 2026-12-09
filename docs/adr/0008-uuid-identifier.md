# ADR 0008: UUIDv7 als Identifikatoren

- **Status:** Angenommen
- **Entschieden am:** 5. Dezember 2026
- **Geltungsbereich:** alle Tabellen, Entities und API-Felder mit IDs

## Kontext

Fortlaufende Nummern (`bigint`) verraten in einer öffentlich lesbaren API, wie
viele Datensätze existieren, und lassen sich durchzählen. Außerdem entstehen sie
erst in der Datenbank; ein Modul kann vor dem Speichern keine ID vergeben.

## Entscheidung

- Alle IDs sind UUIDs der Version 7 (RFC 9562). Die ersten 48 Bit sind die
  Uhrzeit, dadurch bleiben Indizes kompakt und die Sortierung nach `id` folgt
  weiter der Erstellung.
- Die Anwendung vergibt sie (`shared::domain`, `@GeneratedUuidV7`). Für reine
  SQL-Inserts (Demodaten) hat die Datenbank denselben Standardwert
  (`uuid_v7()`, als Standardwert per Flyway `V19`).
- `V19` wandelt vorhandene Daten um, ohne Zeilen der Fachtabellen zu löschen.
  Die Nummer `n` wird zu `00000000-0000-7000-8000-<n hexadezimal>`, auch im
  Audit-Trail und in gespeicherten Events. Nur der 24-Stunden-Speicher der
  Idempotency-Keys wird geleert.

## Konsequenzen

- **Breaking Change der API:** IDs sind Strings. Gespeicherte Links mit Nummern
  funktionieren nicht mehr.
- Eine UUID ersetzt keine Berechtigungsprüfung; sie erschwert nur das Raten.
- UUIDv7 verrät den Erstellungszeitpunkt.
- IDs belegen 16 statt 8 Byte und sind für Menschen unhandlich. Die Oberfläche
  zeigt die letzten acht Zeichen.
- Java 21 und PostgreSQL 15 erzeugen kein UUIDv7, deshalb pflegt das Projekt
  einen eigenen kleinen Generator.
- Zurück geht es nach dem Deployment nur über ein Backup.
