ALTER TABLE scenario ADD COLUMN parameters_changed_by text;
ALTER TABLE scenario ADD COLUMN parameters_changed_at timestamptz;

UPDATE scenario s
SET parameters_changed_by = latest.actor_username, parameters_changed_at = latest.occurred_at
FROM (
    SELECT DISTINCT ON (target_id) target_id, actor_username, occurred_at
    FROM audit_event
    WHERE target_type = 'SCENARIO' AND action IN ('SCENARIO_PARAMETERS_CHANGED', 'SCENARIO_RESET')
    ORDER BY target_id, occurred_at DESC, id DESC
) latest
WHERE latest.target_id = CAST(s.id AS text);
