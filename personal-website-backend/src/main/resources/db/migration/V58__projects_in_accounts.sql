-- Set when the client was signed in while sending the request. Everyone else opens the project by its link only.
ALTER TABLE service_requests ADD COLUMN student_id UUID REFERENCES students (id) ON DELETE SET NULL;
CREATE INDEX idx_service_requests_student ON service_requests (student_id) WHERE student_id IS NOT NULL;
