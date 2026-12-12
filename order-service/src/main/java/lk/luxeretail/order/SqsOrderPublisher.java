package lk.luxeretail.order;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import software.amazon.awssdk.services.sqs.SqsClient;

/** Sends the event after the DB commit. With no queue URL (local run) it only logs. */
@Component
public class SqsOrderPublisher {
    private static final Logger log = LoggerFactory.getLogger(SqsOrderPublisher.class);
    private final ObjectMapper mapper;
    private final String queueUrl;
    private final SqsClient sqs;

    public SqsOrderPublisher(ObjectMapper mapper, @Value("${app.queue-url:}") String queueUrl) {
        this.mapper = mapper;
        this.queueUrl = queueUrl;
        this.sqs = queueUrl.isBlank() ? null : SqsClient.create();
    }

    @TransactionalEventListener
    public void publish(OrderCreated event) throws JsonProcessingException {
        if (sqs == null) {
            log.info("Queue not configured, order {} not sent", event.orderId());
            return;
        }
        String body = mapper.writeValueAsString(event);
        sqs.sendMessage(r -> r.queueUrl(queueUrl).messageBody(body));
    }
}
