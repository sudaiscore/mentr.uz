package uz.mentr.api.group;

/** When monthly payment is due. Stored as PostgreSQL enum payment_due_type. */
public enum PaymentDueType {
    BEGINNING_OF_MONTH,
    END_OF_MONTH
}
