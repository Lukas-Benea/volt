package at.volt3.support;

import at.volt3.support.SupportDtos.TicketDto;
import at.volt3.support.SupportDtos.TicketRequest;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.UUID;
import org.jboss.logging.Logger;

@ApplicationScoped
public class SupportService {

    private static final Logger LOG = Logger.getLogger(SupportService.class);

    @Inject
    SupportMails mails;

    /**
     * Stores the ticket first. A mail failure is logged but does not lose the ticket:
     * the user still gets the ticket number, and support can find it in the database.
     */
    public TicketDto create(UUID userId, TicketRequest req) {
        SupportTicket ticket = QuarkusTransaction.requiringNew().call(() -> persist(userId, req));
        try {
            mails.send(ticket);
        } catch (RuntimeException e) {
            LOG.errorf(e, "Support mails for %s could not be sent", ticket.reference());
        }
        return TicketDto.of(ticket);
    }

    private SupportTicket persist(UUID userId, TicketRequest req) {
        SupportTicket t = new SupportTicket();
        t.userId = userId;
        t.name = req.name().trim();
        t.email = req.email().trim().toLowerCase();
        t.category = req.category();
        t.subject = req.subject().trim();
        t.message = req.message().trim();
        t.persistAndFlush();
        return t;
    }

    @Transactional
    public List<TicketDto> mine(UUID userId) {
        return SupportTicket.<SupportTicket>list("userId = ?1 order by createdAt desc", userId)
                .stream().map(TicketDto::of).toList();
    }
}
