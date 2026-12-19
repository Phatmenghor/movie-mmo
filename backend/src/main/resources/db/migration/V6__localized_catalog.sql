ALTER TABLE movies ADD COLUMN title_km varchar(200),
    ADD COLUMN synopsis_km text,
    ADD COLUMN summary_en varchar(1000),
    ADD COLUMN summary_km varchar(1000);
ALTER TABLE genres ADD COLUMN name_km varchar(80);
