ALTER TABLE business_settings ADD COLUMN financial_year_start_month integer NOT NULL DEFAULT 4 CHECK (financial_year_start_month BETWEEN 1 AND 12);
CREATE TABLE business_logo (id integer PRIMARY KEY CHECK (id = 1), image_data bytea NOT NULL);
