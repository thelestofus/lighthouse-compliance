CREATE INDEX person_result_state_idx ON person_result (run_id, state);
CREATE INDEX obligation_result_course_idx ON obligation_result (run_id, course_id);
CREATE INDEX obligation_result_status_idx ON obligation_result (run_id, compliance_status);
