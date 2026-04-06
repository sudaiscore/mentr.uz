CREATE TYPE payment_status AS ENUM (
    'unpaid',
    'partial',
    'paid',
    'overdue',
    'cancelled'
);

CREATE TYPE payment_method AS ENUM (
    'cash',
    'click',
    'payme'
);

CREATE TABLE payments (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id          UUID NOT NULL,
    student_id          UUID NOT NULL,
    group_id            UUID,
    billing_month       DATE NOT NULL,
    expected_amount     NUMERIC(12,2) NOT NULL,
    paid_amount         NUMERIC(12,2) NOT NULL DEFAULT 0,
    outstanding_amount  NUMERIC(12,2) NOT NULL,
    status              payment_status NOT NULL DEFAULT 'unpaid',
    due_date            DATE NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_payments_teacher
        FOREIGN KEY (teacher_id) REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_payments_student
        FOREIGN KEY (student_id) REFERENCES student_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_payments_group
        FOREIGN KEY (group_id) REFERENCES groups (id) ON DELETE SET NULL,
    CONSTRAINT uq_payments_student_billing_month
        UNIQUE (student_id, billing_month),
    CONSTRAINT chk_payments_expected_amount_positive
        CHECK (expected_amount > 0),
    CONSTRAINT chk_payments_paid_amount_non_negative
        CHECK (paid_amount >= 0),
    CONSTRAINT chk_payments_outstanding_amount_non_negative
        CHECK (outstanding_amount >= 0)
);

CREATE INDEX idx_payments_teacher_id ON payments (teacher_id);
CREATE INDEX idx_payments_student_id ON payments (student_id);
CREATE INDEX idx_payments_group_id ON payments (group_id);
CREATE INDEX idx_payments_status ON payments (status);
CREATE INDEX idx_payments_due_date ON payments (due_date);

CREATE TRIGGER set_payments_updated_at
    BEFORE UPDATE ON payments
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();

CREATE TABLE payment_transactions (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id            UUID NOT NULL,
    payment_id            UUID NOT NULL,
    student_id            UUID NOT NULL,
    amount                NUMERIC(12,2) NOT NULL,
    method                payment_method NOT NULL,
    transaction_reference VARCHAR(255),
    paid_by_user_id       UUID,
    received_by_user_id   UUID,
    notes                 TEXT,
    paid_at               TIMESTAMPTZ NOT NULL,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_payment_transactions_teacher
        FOREIGN KEY (teacher_id) REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_payment_transactions_payment
        FOREIGN KEY (payment_id) REFERENCES payments (id) ON DELETE CASCADE,
    CONSTRAINT fk_payment_transactions_student
        FOREIGN KEY (student_id) REFERENCES student_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_payment_transactions_paid_by_user
        FOREIGN KEY (paid_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_payment_transactions_received_by_user
        FOREIGN KEY (received_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_payment_transactions_amount_positive
        CHECK (amount > 0)
);

CREATE INDEX idx_payment_transactions_payment_id ON payment_transactions (payment_id);
CREATE INDEX idx_payment_transactions_teacher_id ON payment_transactions (teacher_id);
CREATE INDEX idx_payment_transactions_student_id ON payment_transactions (student_id);
CREATE INDEX idx_payment_transactions_paid_at_desc ON payment_transactions (payment_id, paid_at DESC);
CREATE UNIQUE INDEX uq_payment_transactions_reference_not_null
    ON payment_transactions (transaction_reference)
    WHERE transaction_reference IS NOT NULL;

CREATE TRIGGER set_payment_transactions_updated_at
    BEFORE UPDATE ON payment_transactions
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();
