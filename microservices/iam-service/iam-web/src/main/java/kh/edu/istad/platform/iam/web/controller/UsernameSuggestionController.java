package kh.edu.istad.platform.iam.web.controller;

import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import kh.edu.istad.platform.iam.port.out.user.PendingRegistrationRepository;
import kh.edu.istad.platform.iam.usecase.user.RecoverPasswordUseCase;
import kh.edu.istad.platform.iam.usecase.user.SuggestUsernameUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;

@RestController
@RequiredArgsConstructor
public class UsernameSuggestionController {
    private final SuggestUsernameUseCase usernames;
    private final PendingRegistrationRepository limits;
    private final Clock clock;
    public record Request(@Size(max=100) String givenName, @Size(max=100) String familyName, @Size(max=255) String email) {}
    public record Suggestion(String username) {}

    // POST keeps personal details out of browser history, query strings, and access-log URLs.
    @PostMapping("/register/username")
    public Suggestion suggest(@Valid @ModelAttribute Request input,HttpServletRequest request,HttpServletResponse response) {
        response.setHeader("Cache-Control","no-store");
        if(!limits.allow(RecoverPasswordUseCase.digest("username-ip:"+request.getRemoteAddr()),60,Duration.ofMinutes(15),clock.instant()))
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Too many username suggestions. Enter your own username or try again later.");
        return new Suggestion(usernames.suggest(input.givenName(),input.familyName(),input.email()));
    }
}
