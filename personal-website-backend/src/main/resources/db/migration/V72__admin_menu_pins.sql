-- The tabs an admin keeps at the top of the menu, the same on every device.
CREATE TABLE admin_menu_pins (
    user_id  UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    item     VARCHAR(40) NOT NULL,
    position INTEGER     NOT NULL,
    PRIMARY KEY (user_id, item)
);
