ALTER TABLE job_applications ADD COLUMN interview_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE job_applications ADD COLUMN interview_details VARCHAR(255);
