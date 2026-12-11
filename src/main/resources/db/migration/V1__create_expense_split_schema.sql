CREATE TABLE user_accounts (
    id UUID PRIMARY KEY,
    email VARCHAR(320) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_user_accounts_email_not_blank CHECK (btrim(email) <> ''),
    CONSTRAINT ck_user_accounts_display_name_not_blank CHECK (btrim(display_name) <> '')
);

CREATE UNIQUE INDEX uq_user_accounts_email_lower
    ON user_accounts (lower(email));

CREATE TABLE expense_groups (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    currency_code VARCHAR(3) NOT NULL,
    created_by_user_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_expense_groups_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_expense_groups_currency_code CHECK (currency_code ~ '^[A-Z]{3}$'),
    CONSTRAINT fk_expense_groups_created_by
        FOREIGN KEY (created_by_user_id)
        REFERENCES user_accounts (id)
);

CREATE TABLE group_members (
    group_id UUID NOT NULL,
    user_id UUID NOT NULL,
    joined_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    left_at TIMESTAMPTZ,
    PRIMARY KEY (group_id, user_id),
    CONSTRAINT fk_group_members_group
        FOREIGN KEY (group_id)
        REFERENCES expense_groups (id),
    CONSTRAINT fk_group_members_user
        FOREIGN KEY (user_id)
        REFERENCES user_accounts (id)
);

CREATE INDEX ix_group_members_user_id
    ON group_members (user_id);

CREATE TABLE expenses (
    id UUID PRIMARY KEY,
    group_id UUID NOT NULL,
    payer_user_id UUID NOT NULL,
    created_by_user_id UUID NOT NULL,
    description VARCHAR(500) NOT NULL,
    total_amount NUMERIC(19, 4) NOT NULL,
    split_method VARCHAR(20) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_expenses_description_not_blank CHECK (btrim(description) <> ''),
    CONSTRAINT ck_expenses_total_amount_positive CHECK (total_amount > 0),
    CONSTRAINT ck_expenses_split_method
        CHECK (split_method IN ('EQUAL', 'EXACT', 'PERCENTAGE')),
    CONSTRAINT uq_expenses_id_group UNIQUE (id, group_id),
    CONSTRAINT fk_expenses_payer_membership
        FOREIGN KEY (group_id, payer_user_id)
        REFERENCES group_members (group_id, user_id),
    CONSTRAINT fk_expenses_creator_membership
        FOREIGN KEY (group_id, created_by_user_id)
        REFERENCES group_members (group_id, user_id)
);

CREATE INDEX ix_expenses_group_occurred_at
    ON expenses (group_id, occurred_at DESC);

CREATE TABLE expense_reversals (
    id UUID PRIMARY KEY,
    expense_id UUID NOT NULL,
    group_id UUID NOT NULL,
    reversed_by_user_id UUID NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_expense_reversals_expense UNIQUE (expense_id),
    CONSTRAINT ck_expense_reversals_reason_not_blank CHECK (btrim(reason) <> ''),
    CONSTRAINT fk_expense_reversals_expense_group
        FOREIGN KEY (expense_id, group_id)
        REFERENCES expenses (id, group_id),
    CONSTRAINT fk_expense_reversals_actor_membership
        FOREIGN KEY (group_id, reversed_by_user_id)
        REFERENCES group_members (group_id, user_id)
);

CREATE TABLE expense_shares (
    expense_id UUID NOT NULL,
    group_id UUID NOT NULL,
    user_id UUID NOT NULL,
    share_amount NUMERIC(19, 4) NOT NULL,
    percentage_value NUMERIC(7, 4),
    PRIMARY KEY (expense_id, user_id),
    CONSTRAINT ck_expense_shares_amount_non_negative CHECK (share_amount >= 0),
    CONSTRAINT ck_expense_shares_percentage_range
        CHECK (percentage_value IS NULL OR percentage_value BETWEEN 0 AND 100),
    CONSTRAINT fk_expense_shares_expense_group
        FOREIGN KEY (expense_id, group_id)
        REFERENCES expenses (id, group_id),
    CONSTRAINT fk_expense_shares_group_member
        FOREIGN KEY (group_id, user_id)
        REFERENCES group_members (group_id, user_id)
);

CREATE INDEX ix_expense_shares_group_user
    ON expense_shares (group_id, user_id);

CREATE TABLE settlements (
    id UUID PRIMARY KEY,
    group_id UUID NOT NULL,
    paying_user_id UUID NOT NULL,
    receiving_user_id UUID NOT NULL,
    recorded_by_user_id UUID NOT NULL,
    amount NUMERIC(19, 4) NOT NULL,
    settled_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_settlements_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_settlements_distinct_members CHECK (paying_user_id <> receiving_user_id),
    CONSTRAINT uq_settlements_id_group UNIQUE (id, group_id),
    CONSTRAINT fk_settlements_payer_membership
        FOREIGN KEY (group_id, paying_user_id)
        REFERENCES group_members (group_id, user_id),
    CONSTRAINT fk_settlements_receiver_membership
        FOREIGN KEY (group_id, receiving_user_id)
        REFERENCES group_members (group_id, user_id),
    CONSTRAINT fk_settlements_recorder_membership
        FOREIGN KEY (group_id, recorded_by_user_id)
        REFERENCES group_members (group_id, user_id)
);

CREATE INDEX ix_settlements_group_settled_at
    ON settlements (group_id, settled_at DESC);

CREATE TABLE settlement_reversals (
    id UUID PRIMARY KEY,
    settlement_id UUID NOT NULL,
    group_id UUID NOT NULL,
    reversed_by_user_id UUID NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_settlement_reversals_settlement UNIQUE (settlement_id),
    CONSTRAINT ck_settlement_reversals_reason_not_blank CHECK (btrim(reason) <> ''),
    CONSTRAINT fk_settlement_reversals_settlement_group
        FOREIGN KEY (settlement_id, group_id)
        REFERENCES settlements (id, group_id),
    CONSTRAINT fk_settlement_reversals_actor_membership
        FOREIGN KEY (group_id, reversed_by_user_id)
        REFERENCES group_members (group_id, user_id)
);

CREATE VIEW group_member_balances AS
SELECT
    membership.group_id,
    membership.user_id,
    COALESCE(SUM(activity.net_amount), 0::NUMERIC(19, 4)) AS net_balance
FROM group_members AS membership
LEFT JOIN (
    SELECT group_id, payer_user_id AS user_id, total_amount AS net_amount
    FROM expenses
    UNION ALL
    SELECT group_id, user_id, -share_amount AS net_amount
    FROM expense_shares
    UNION ALL
    SELECT reversal.group_id, expense.payer_user_id, -expense.total_amount
    FROM expense_reversals AS reversal
    JOIN expenses AS expense
        ON expense.id = reversal.expense_id
       AND expense.group_id = reversal.group_id
    UNION ALL
    SELECT reversal.group_id, share.user_id, share.share_amount
    FROM expense_reversals AS reversal
    JOIN expense_shares AS share
        ON share.expense_id = reversal.expense_id
       AND share.group_id = reversal.group_id
    UNION ALL
    SELECT group_id, paying_user_id AS user_id, amount AS net_amount
    FROM settlements
    UNION ALL
    SELECT group_id, receiving_user_id AS user_id, -amount AS net_amount
    FROM settlements
    UNION ALL
    SELECT reversal.group_id, settlement.paying_user_id, -settlement.amount
    FROM settlement_reversals AS reversal
    JOIN settlements AS settlement
        ON settlement.id = reversal.settlement_id
       AND settlement.group_id = reversal.group_id
    UNION ALL
    SELECT reversal.group_id, settlement.receiving_user_id, settlement.amount
    FROM settlement_reversals AS reversal
    JOIN settlements AS settlement
        ON settlement.id = reversal.settlement_id
       AND settlement.group_id = reversal.group_id
) AS activity
    ON activity.group_id = membership.group_id
   AND activity.user_id = membership.user_id
GROUP BY membership.group_id, membership.user_id;
