package uz.mentr.api.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/**
 * Extension of {@link BaseEntity} that adds a UUID primary key.
 * Most entities in the system extend this class.
 *
 * <p>The PK uses {@link GenerationType#UUID} (Hibernate 6+) which
 * maps to {@code DEFAULT gen_random_uuid()} in PostgreSQL — the
 * DB generates the UUID on insert, Hibernate reads it back.</p>
 */
@Getter
@Setter
@MappedSuperclass
public abstract class BaseEntityWithId extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false,
            columnDefinition = "UUID")
    private UUID id;
}
