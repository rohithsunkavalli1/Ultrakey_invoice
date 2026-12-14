ALTER TABLE business_settings ADD COLUMN pdf_template VARCHAR(10) NOT NULL DEFAULT 'modern' CHECK (pdf_template IN ('modern','classic'));
