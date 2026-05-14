-- Expand file_path to TEXT for storing export JSON data
ALTER TABLE data_export_requests ALTER COLUMN file_path TYPE TEXT;
