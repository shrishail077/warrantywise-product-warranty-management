-- WarrantyWise Initial Database Schema

CREATE TABLE user_accounts (
    id            UUID         PRIMARY KEY,
    email         VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(150) NOT NULL,
    role          VARCHAR(30)  NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_user_accounts_email UNIQUE (email),
    CONSTRAINT chk_user_accounts_role CHECK (role IN ('ADMIN', 'CUSTOMER', 'SERVICE_CENTER'))
);

CREATE INDEX idx_user_accounts_role ON user_accounts (role);

CREATE TABLE products (
    id                       UUID          PRIMARY KEY,
    sku                      VARCHAR(64)   NOT NULL,
    name                     VARCHAR(150)  NOT NULL,
    category                 VARCHAR(100)  NOT NULL,
    brand                    VARCHAR(100)  NOT NULL,
    description              VARCHAR(2000),
    warranty_duration_months INTEGER       NOT NULL,
    active                   BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at               TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at               TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_products_sku UNIQUE (sku),
    CONSTRAINT chk_products_warranty_months CHECK (warranty_duration_months > 0)
);

CREATE INDEX idx_products_active ON products (active);
CREATE INDEX idx_products_category ON products (category);

CREATE TABLE customers (
    id         UUID         PRIMARY KEY,
    user_id    UUID         NOT NULL,
    full_name  VARCHAR(150) NOT NULL,
    email      VARCHAR(150) NOT NULL,
    phone      VARCHAR(30),
    address    VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_customers_user_id UNIQUE (user_id),
    CONSTRAINT uk_customers_email UNIQUE (email),
    CONSTRAINT fk_customers_user FOREIGN KEY (user_id) REFERENCES user_accounts (id)
);

CREATE TABLE service_centers (
    id         UUID         PRIMARY KEY,
    user_id    UUID,
    code       VARCHAR(50)  NOT NULL,
    name       VARCHAR(150) NOT NULL,
    email      VARCHAR(150) NOT NULL,
    phone      VARCHAR(30)  NOT NULL,
    city       VARCHAR(100) NOT NULL,
    address    VARCHAR(500) NOT NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_service_centers_code UNIQUE (code),
    CONSTRAINT uk_service_centers_email UNIQUE (email),
    CONSTRAINT uk_service_centers_user_id UNIQUE (user_id),
    CONSTRAINT fk_service_centers_user FOREIGN KEY (user_id) REFERENCES user_accounts (id)
);

CREATE INDEX idx_service_centers_active ON service_centers (active);
CREATE INDEX idx_service_centers_city ON service_centers (city);

CREATE TABLE product_registrations (
    id                   UUID         PRIMARY KEY,
    customer_id          UUID         NOT NULL,
    product_id           UUID         NOT NULL,
    serial_number        VARCHAR(100) NOT NULL,
    purchase_date        DATE         NOT NULL,
    warranty_start_date  DATE         NOT NULL,
    warranty_expiry_date DATE         NOT NULL,
    invoice_number       VARCHAR(100),
    created_at           TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_registrations_serial_number UNIQUE (serial_number),
    CONSTRAINT fk_registrations_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT fk_registrations_product FOREIGN KEY (product_id) REFERENCES products (id)
);

CREATE INDEX idx_registrations_customer_id ON product_registrations (customer_id);
CREATE INDEX idx_registrations_product_id ON product_registrations (product_id);
CREATE INDEX idx_registrations_expiry ON product_registrations (warranty_expiry_date);

CREATE TABLE warranty_claims (
    id                UUID          PRIMARY KEY,
    claim_number      VARCHAR(50)   NOT NULL,
    registration_id   UUID          NOT NULL,
    customer_id       UUID          NOT NULL,
    issue_description VARCHAR(2000) NOT NULL,
    status            VARCHAR(30)   NOT NULL,
    admin_remarks     VARCHAR(1000),
    rejection_reason  VARCHAR(1000),
    submitted_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL,
    version           BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT uk_warranty_claims_number UNIQUE (claim_number),
    CONSTRAINT fk_claims_registration FOREIGN KEY (registration_id) REFERENCES product_registrations (id),
    CONSTRAINT fk_claims_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT chk_claims_status CHECK (status IN (
        'SUBMITTED', 'UNDER_REVIEW', 'APPROVED', 'REJECTED',
        'ASSIGNED', 'IN_REPAIR', 'REPAIRED', 'COMPLETED'
    ))
);

CREATE INDEX idx_claims_registration_id ON warranty_claims (registration_id);
CREATE INDEX idx_claims_customer_id ON warranty_claims (customer_id);
CREATE INDEX idx_claims_status ON warranty_claims (status);

CREATE TABLE repair_assignments (
    id                UUID          PRIMARY KEY,
    claim_id          UUID          NOT NULL,
    service_center_id UUID          NOT NULL,
    status            VARCHAR(30)   NOT NULL,
    repair_remarks    VARCHAR(1000),
    assigned_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    started_at        TIMESTAMP WITH TIME ZONE,
    repaired_at       TIMESTAMP WITH TIME ZONE,
    completed_at      TIMESTAMP WITH TIME ZONE,
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL,
    version           BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT uk_repair_assignments_claim_id UNIQUE (claim_id),
    CONSTRAINT fk_repairs_claim FOREIGN KEY (claim_id) REFERENCES warranty_claims (id),
    CONSTRAINT fk_repairs_service_center FOREIGN KEY (service_center_id) REFERENCES service_centers (id),
    CONSTRAINT chk_repairs_status CHECK (status IN ('ASSIGNED', 'IN_REPAIR', 'REPAIRED', 'COMPLETED'))
);

CREATE INDEX idx_repairs_service_center_id ON repair_assignments (service_center_id);
CREATE INDEX idx_repairs_status ON repair_assignments (status);

CREATE TABLE claim_history (
    id              UUID          PRIMARY KEY,
    claim_id        UUID          NOT NULL,
    previous_status VARCHAR(30),
    new_status      VARCHAR(30)   NOT NULL,
    changed_by      VARCHAR(150)  NOT NULL,
    changed_by_role VARCHAR(50)   NOT NULL,
    remarks         VARCHAR(1000),
    changed_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_claim_history_claim FOREIGN KEY (claim_id) REFERENCES warranty_claims (id)
);

CREATE INDEX idx_claim_history_claim_changed ON claim_history (claim_id, changed_at);

CREATE TABLE notifications (
    id                UUID          PRIMARY KEY,
    recipient_user_id UUID          NOT NULL,
    claim_id          UUID,
    title             VARCHAR(200)  NOT NULL,
    message           VARCHAR(1000) NOT NULL,
    type              VARCHAR(40)   NOT NULL,
    is_read           BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_notifications_recipient FOREIGN KEY (recipient_user_id) REFERENCES user_accounts (id),
    CONSTRAINT fk_notifications_claim FOREIGN KEY (claim_id) REFERENCES warranty_claims (id)
);

CREATE INDEX idx_notifications_recipient_read ON notifications (recipient_user_id, is_read, created_at);
CREATE INDEX idx_notifications_claim_id ON notifications (claim_id);
