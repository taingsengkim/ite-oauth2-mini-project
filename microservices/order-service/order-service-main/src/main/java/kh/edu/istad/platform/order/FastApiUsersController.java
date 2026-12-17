package kh.edu.istad.platform.order;

import java.util.List;

import kh.edu.istad.platform.order.domain.dto.FastApiUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Mono;

@RestController
public class FastApiUsersController {

    public FastApiUsersController(@LoadBalanced WebClient.Builder builder) {
        this.fastApiClient = builder.clone()
                .baseUrl("http://fastapi-service")
                .build();
    }
    private final WebClient fastApiClient;
//    public FastApiUsersController(
//            @Value("${fastapi.base-url:http://localhost:8000}") String baseUrl) {
//        this.fastApiClient = WebClient.builder().baseUrl(baseUrl).build();
//    }
    @GetMapping("/fastapi/users")
    public Mono<List<FastApiUser>> getFastApiUsers() {
        return fastApiClient.get()
                .uri("/demo/users")
                .retrieve()
                .bodyToFlux(FastApiUser.class)
                .collectList();
    }
}