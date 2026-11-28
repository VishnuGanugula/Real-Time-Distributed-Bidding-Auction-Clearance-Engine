CREATE UNIQUE INDEX IF NOT EXISTS uq_active_payment_per_auction
ON payments_table (auction_id)
WHERE status IN ('PENDING', 'COMPLETED');
