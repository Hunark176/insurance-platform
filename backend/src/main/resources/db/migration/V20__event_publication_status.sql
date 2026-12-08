-- Spring Modulith 2 tracks the lifecycle of each event publication (schema v2):
-- status (PUBLISHED, PROCESSING, COMPLETED, FAILED, RESUBMITTED, ABANDONED), the number of
-- completion attempts and the time of the last resubmission. Columns as in Modulith's own
-- schema-postgresql.sql (v2).
--
-- completion_attempts is a primitive int in the JPA entity, so existing rows must not be null.
alter table event_publication
    add column status                 text,
    add column completion_attempts    integer not null default 0,
    add column last_resubmission_date timestamp with time zone;

alter table event_publication_archive
    add column status                 text,
    add column completion_attempts    integer not null default 0,
    add column last_resubmission_date timestamp with time zone;

-- Modulith 2 finds completed publications by status (e.g. to delete old ones), so rows completed
-- before this migration get that status. Incomplete rows keep status null, which Modulith treats
-- as failed and re-delivers, as before.
update event_publication set status = 'COMPLETED' where completion_date is not null;
update event_publication_archive set status = 'COMPLETED' where completion_date is not null;
