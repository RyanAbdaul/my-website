-- V46: editable home-page hero art (character + sword), positions in % of the square art box.
CREATE TABLE site_hero (
    id                  INTEGER PRIMARY KEY CHECK (id = 1),
    character_image_url VARCHAR(1000),
    character_x         DOUBLE PRECISION NOT NULL,
    character_y         DOUBLE PRECISION NOT NULL,
    character_width     DOUBLE PRECISION NOT NULL,
    character_rotation  DOUBLE PRECISION NOT NULL DEFAULT 0,
    sword_image_url     VARCHAR(1000),
    sword_x             DOUBLE PRECISION NOT NULL,
    sword_y             DOUBLE PRECISION NOT NULL,
    sword_width         DOUBLE PRECISION NOT NULL,
    sword_rotation      DOUBLE PRECISION NOT NULL DEFAULT 0,
    sword_visible       BOOLEAN NOT NULL DEFAULT TRUE,
    sword_float         BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Matches the original layout: character fills the box, sword across the chest.
INSERT INTO site_hero (id, character_x, character_y, character_width, sword_x, sword_y, sword_width)
VALUES (1, 50, 50, 100, 50.5, 76.75, 85);
