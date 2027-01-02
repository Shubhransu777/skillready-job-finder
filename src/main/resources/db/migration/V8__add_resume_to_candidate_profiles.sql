ALTER TABLE candidate_profiles ADD COLUMN resume_filename VARCHAR(255);
ALTER TABLE candidate_profiles ADD COLUMN resume_content_type VARCHAR(100);
ALTER TABLE candidate_profiles ADD COLUMN resume_data BYTEA;
ALTER TABLE candidate_profiles ADD COLUMN resume_uploaded_at TIMESTAMP WITH TIME ZONE;
