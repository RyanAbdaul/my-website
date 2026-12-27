-- Examples that make an assignment's question clear: what goes in, what must come out, and why.
CREATE TABLE assignment_examples (
    assignment_id UUID    NOT NULL REFERENCES assignments (id) ON DELETE CASCADE,
    order_index   INTEGER NOT NULL,
    input         TEXT,
    output        TEXT    NOT NULL,
    explanation   TEXT,
    PRIMARY KEY (assignment_id, order_index)
);
