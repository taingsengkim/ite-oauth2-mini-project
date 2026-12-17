package kh.edu.istad.platform.notifcation.listener;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class MessageEventListener
{
    @KafkaListener(
            topics = "order-message-event",
            groupId = "${spring.application.name}"
    )
    public void listen(String message) {
        log.info("Message : {}",message);
    }
}
