package at.volt3.support;

import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** The two mails per ticket: one to the support mailbox, one confirmation to the user. */
@ApplicationScoped
public class SupportMails {

    @Inject
    Mailer mailer;

    @ConfigProperty(name = "volt.support.mailbox")
    String supportMailbox;

    public void send(SupportTicket t) {
        String ref = t.reference();
        Mail toSupport = Mail.withText(supportMailbox,
                        "[%s] %s".formatted(ref, t.subject),
                        """
                        New support request

                        Ticket:   %s
                        Category: %s
                        From:     %s <%s>
                        Account:  %s

                        %s
                        """.formatted(ref, t.category, t.name, t.email,
                                t.userId == null ? "not logged in" : t.userId, t.message))
                .setReplyTo(t.email);

        Mail toUser = Mail.withText(t.email,
                "We received your request %s".formatted(ref),
                """
                Hi %s,

                thanks for writing to us. Your request has the number %s.
                We usually answer within two working days. Reply to this mail if you want to add anything.

                Your message:
                %s

                Volt³ Support
                """.formatted(t.name, ref, t.message));

        mailer.send(toSupport, toUser);
    }
}
