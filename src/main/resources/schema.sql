CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    mobile_number VARCHAR(15) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    address TEXT,
    state VARCHAR(50),
    district VARCHAR(50),
    pincode VARCHAR(10),
    active BOOLEAN DEFAULT TRUE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS user_session (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_id VARCHAR(100) NOT NULL UNIQUE,
    login_time DATETIME NOT NULL,
    expiry_time DATETIME NOT NULL,
    active BOOLEAN DEFAULT TRUE,
    device_name VARCHAR(100),
    app_version VARCHAR(20),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS subscription_audit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    mobile_number VARCHAR(15) NOT NULL,
    subscription_id BIGINT,
    payment_id VARCHAR(100),
    event VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL,
    amount DECIMAL(10,2),
    start_date DATE,
    end_date DATE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS subscription (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    mobile_number VARCHAR(15) NOT NULL UNIQUE,
    plan_name VARCHAR(50),
    amount DECIMAL(10,2),
    start_date DATE,
    end_date DATE,
    status VARCHAR(20),
    sms_status VARCHAR(20) DEFAULT 'INACTIVE',
    payment_id VARCHAR(100),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS payment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    gateway VARCHAR(30),
    gateway_payment_id VARCHAR(100),
    gateway_session_id VARCHAR(200),
    amount DECIMAL(10,2),
    status VARCHAR(30),
    payment_date DATETIME,
    remarks VARCHAR(500),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS rubber_price (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    price_date DATE NOT NULL,
    quality VARCHAR(20),
    price DECIMAL(10,2),
    created_by BIGINT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS user_payment_status (
    mobile_number VARCHAR(15) PRIMARY KEY,
    payment_received BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(1) NOT NULL DEFAULT 'P',
    sms_alert_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS rubber_price_prediction (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    prediction_date DATE NOT NULL UNIQUE,
    predicted_price DECIMAL(10,2) NOT NULL,
    generated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    method VARCHAR(50)
);

CREATE TABLE IF NOT EXISTS sms_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    mobile_number VARCHAR(15),
    message TEXT,
    status VARCHAR(30),
    provider_response TEXT,
    sent_time DATETIME,
    FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS app_config (
    config_key VARCHAR(100) PRIMARY KEY,
    config_value VARCHAR(200)
);

CREATE TABLE IF NOT EXISTS admin_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) UNIQUE,
    password VARCHAR(200),
    role VARCHAR(30),
    active BOOLEAN DEFAULT TRUE
);
