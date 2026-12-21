ALTER TABLE media_assets
    ADD COLUMN small_width integer CHECK (small_width > 0),
    ADD COLUMN small_height integer CHECK (small_height > 0),
    ADD COLUMN medium_width integer CHECK (medium_width > 0),
    ADD COLUMN medium_height integer CHECK (medium_height > 0),
    ADD COLUMN original_width integer CHECK (original_width > 0),
    ADD COLUMN original_height integer CHECK (original_height > 0);
