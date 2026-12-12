ALTER TABLE ifcam_sync_change
    ADD COLUMN source_file text,
    ADD COLUMN source_row integer,
    ADD COLUMN movement_id text;

CREATE INDEX ifcam_sync_change_external_idx ON ifcam_sync_change (sync_run_id, external_id, change_order);
CREATE INDEX ifcam_sync_change_field_idx ON ifcam_sync_change (sync_run_id, field, change_order);
