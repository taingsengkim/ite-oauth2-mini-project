package kh.edu.istad.platform.order.restapi.controller;

import kh.edu.istad.platform.order.domain.usecase.MessagePublishUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Map;


// Rest Api Call Domain
@RestController
@RequestMapping("/api/test/messages")
@RequiredArgsConstructor
public class MessageController {
    private final MessagePublishUseCase publishUseCase;

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Mono<Map<String,Object>> publishMessage(@RequestParam String message) {
        publishUseCase.execute(message);
        return Mono.just(Map.of("message","Message has been published successfully."));
    }

}
