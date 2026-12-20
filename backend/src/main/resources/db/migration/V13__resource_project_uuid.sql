ALTER TABLE media_projects ADD COLUMN id uuid NOT NULL DEFAULT gen_random_uuid();
ALTER TABLE media_projects ADD CONSTRAINT media_projects_code_key UNIQUE (code);

-- Keep the storage namespace tied to the project code so existing paths remain valid.
ALTER TABLE media_assets DROP CONSTRAINT media_assets_project_fk;
ALTER TABLE media_projects DROP CONSTRAINT media_projects_pkey;
ALTER TABLE media_projects ADD CONSTRAINT media_projects_pkey PRIMARY KEY (id);
ALTER TABLE media_assets ADD CONSTRAINT media_assets_project_fk
    FOREIGN KEY (project) REFERENCES media_projects(code);
