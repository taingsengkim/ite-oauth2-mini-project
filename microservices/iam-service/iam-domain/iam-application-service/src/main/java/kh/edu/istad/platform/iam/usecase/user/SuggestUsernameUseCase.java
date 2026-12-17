package kh.edu.istad.platform.iam.usecase.user;

import kh.edu.istad.platform.iam.port.out.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.text.Normalizer;
import java.util.Locale;
import java.security.SecureRandom;

/** Suggestions are not reservations. Account creation still enforces database uniqueness. */
@Service
@RequiredArgsConstructor
public class SuggestUsernameUseCase {
    private final UserRepository users;
    private static final SecureRandom RANDOM = new SecureRandom();

    public String suggest(String givenName, String familyName, String email) {
        String base = normalize(text(givenName) + "." + text(familyName));
        if (base.length() < 3) {
            String value = text(email);
            int at = value.indexOf('@');
            base = normalize(at >= 0 ? value.substring(0, at) : value);
        }
        if (base.length() < 3) base = "user";
        base = base.substring(0, Math.min(base.length(), 40)).replaceAll("[._-]+$", "");
        if (!users.isUsernameRegistered(base)) return base;
        for (int attempt = 0; attempt < 12; attempt++) {
            String candidate = base + String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
            if (!users.isUsernameRegistered(candidate)) return candidate;
        }
        throw new IllegalStateException("Could not suggest a username. Try again.");
    }
    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT)
                .replaceAll("\\p{M}+", "").replaceAll("[^a-z0-9._-]+", ".")
                .replaceAll("[._-]{2,}", ".").replaceAll("^[._-]+|[._-]+$", "");
    }
    private static String text(String value) { return value == null ? "" : value.strip(); }
}
