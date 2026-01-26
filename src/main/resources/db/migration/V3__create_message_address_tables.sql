CREATE TABLE IF NOT EXISTS message_to_addresses (
    message_id BIGINT REFERENCES messages(id) ON DELETE CASCADE,
    address TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_message_to_addresses_mid ON message_to_addresses(message_id);

CREATE TABLE IF NOT EXISTS message_cc_addresses (
    message_id BIGINT REFERENCES messages(id) ON DELETE CASCADE,
    address TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_message_cc_addresses_mid ON message_cc_addresses(message_id);
