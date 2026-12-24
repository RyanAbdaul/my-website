-- How big the owner's photo is on the About page and where it stands, in % of its square place.
-- Empty: the whole photo, in the middle, on the ground.
ALTER TABLE users
    ADD COLUMN photo_size DOUBLE PRECISION CHECK (photo_size BETWEEN 20 AND 250),
    ADD COLUMN photo_x DOUBLE PRECISION CHECK (photo_x BETWEEN -50 AND 150),
    ADD COLUMN photo_y DOUBLE PRECISION CHECK (photo_y BETWEEN -50 AND 200);
