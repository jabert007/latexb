DELETE FROM app_config WHERE config_key = 'FIRST_MONTH_PRICE';

INSERT IGNORE INTO app_config (config_key, config_value) VALUES
('MONTHLY_PRICE', '10'),
('SMS_ENABLED', 'true'),
('UPI_ID', 'latexb@upi'),
('UPI_NAME', 'LATEXB Rubber Services');

-- Dummy prices for local development/demo. They cover the previous two days and today.
INSERT INTO rubber_price (price_date, quality, price, created_at)
SELECT CURRENT_DATE - INTERVAL '2' DAY, 'RSS4', 182.00, CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM rubber_price
    WHERE price_date = CURRENT_DATE - INTERVAL '2' DAY AND quality = 'RSS4'
);
INSERT INTO rubber_price (price_date, quality, price, created_at)
SELECT CURRENT_DATE - INTERVAL '1' DAY, 'RSS4', 184.50, CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM rubber_price
    WHERE price_date = CURRENT_DATE - INTERVAL '1' DAY AND quality = 'RSS4'
);
INSERT INTO rubber_price (price_date, quality, price, created_at)
SELECT CURRENT_DATE, 'RSS4', 186.00, CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM rubber_price
    WHERE price_date = CURRENT_DATE AND quality = 'RSS4'
);

-- Sample prices for the three application grades.
INSERT INTO rubber_price (price_date, quality, price, created_at)
SELECT CURRENT_DATE, 'GRADE 1', 190.00, CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM rubber_price
    WHERE price_date = CURRENT_DATE AND quality = 'GRADE 1'
);
INSERT INTO rubber_price (price_date, quality, price, created_at)
SELECT CURRENT_DATE, 'GRADE 2', 185.00, CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM rubber_price
    WHERE price_date = CURRENT_DATE AND quality = 'GRADE 2'
);
INSERT INTO rubber_price (price_date, quality, price, created_at)
SELECT CURRENT_DATE, 'GRADE 3', 180.00, CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM rubber_price
    WHERE price_date = CURRENT_DATE AND quality = 'GRADE 3'
);
