-- The owner's pages on other sites, shown as pixel buttons in the footer and on the About page.
-- "icon" is a drawn icon ("pixel:tiktok") or the address of an uploaded picture, like course covers.
CREATE TABLE social_links (
    position INTEGER PRIMARY KEY,
    name     VARCHAR(40)  NOT NULL,
    url      VARCHAR(500) NOT NULL,
    icon     VARCHAR(500) NOT NULL,
    color    VARCHAR(7)   NOT NULL,
    visible  BOOLEAN      NOT NULL
);
