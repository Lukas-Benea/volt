package at.volt3.support;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "support_ticket")
public class SupportTicket extends PanacheEntityBase {

    public enum Category { PLANNING, ACCOUNT, BUG, OTHER }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    /** Filled by the database sequence on insert. */
    @Generated
    @Column(insertable = false, updatable = false)
    public Integer number;

    @Column(name = "user_id")
    public UUID userId;

    @Column(nullable = false)
    public String name;

    @Column(nullable = false, columnDefinition = "citext")
    public String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public Category category;

    @Column(nullable = false)
    public String subject;

    @Column(nullable = false)
    public String message;

    @Column(nullable = false)
    public String status = "OPEN";

    @Column(name = "created_at", nullable = false, updatable = false)
    public Instant createdAt = Instant.now();

    public String reference() {
        return formatReference(number);
    }

    public static String formatReference(int number) {
        return "VOLT-%04d".formatted(number);
    }
}
