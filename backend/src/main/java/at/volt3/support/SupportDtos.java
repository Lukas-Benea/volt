package at.volt3.support;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class SupportDtos {

    private SupportDtos() {}

    public record TicketRequest(
            @NotBlank @Size(min = 2, max = 60) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotNull SupportTicket.Category category,
            @NotBlank @Size(min = 3, max = 120) String subject,
            @NotBlank @Size(min = 10, max = 4000) String message) {}

    public record TicketDto(String reference, SupportTicket.Category category, String subject, String status,
                            Instant createdAt) {
        public static TicketDto of(SupportTicket t) {
            return new TicketDto(t.reference(), t.category, t.subject, t.status, t.createdAt);
        }
    }
}
