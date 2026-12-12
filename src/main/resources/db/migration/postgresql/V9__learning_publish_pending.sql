ALTER TABLE import_file ADD COLUMN learning_publish_pending boolean NOT NULL DEFAULT false;

CREATE INDEX import_file_learning_publish_pending_idx ON import_file (learning_publish_pending);
