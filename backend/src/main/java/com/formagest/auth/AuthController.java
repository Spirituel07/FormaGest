package com.formagest.auth;

import com.formagest.common.ApiException;
import com.formagest.config.AuthUser;
import com.formagest.config.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record LoginRequest(
            @NotBlank(message = "L'e-mail est obligatoire") String email,
            @NotBlank(message = "Le mot de passe est obligatoire") String password,
            @NotBlank(message = "Le profil est obligatoire")
            @Pattern(regexp = "ADMIN|FORMATEUR|APPRENANT", message = "Profil invalide") String role) {
    }

    public record UserDto(long id, String firstName, String lastName, String email, String role) {
    }

    public record LoginResponse(String accessToken, UserDto user) {
    }

    private record Account(long id, String firstName, String lastName, String email, String password,
                           String role, boolean enabled) {
    }

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    // Hash factice : permet de comparer en temps constant même si l'e-mail est inconnu.
    private final String dummyHash;

    public AuthController(JdbcTemplate jdbc, PasswordEncoder encoder, JwtService jwtService) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.jwtService = jwtService;
        this.dummyHash = encoder.encode("formagest-dummy-password");
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        List<Account> found = jdbc.query(
                "select id, first_name, last_name, email, password, role, enabled from users where lower(email) = lower(?)",
                (rs, i) -> new Account(rs.getLong("id"), rs.getString("first_name"), rs.getString("last_name"),
                        rs.getString("email"), rs.getString("password"), rs.getString("role"), rs.getBoolean("enabled")),
                request.email().trim());

        Account account = found.isEmpty() ? null : found.get(0);
        boolean passwordOk = encoder.matches(request.password(), account == null ? dummyHash : account.password());
        // Même message dans tous les cas d'échec : on ne révèle ni l'existence du compte ni son profil.
        if (account == null || !passwordOk || !account.enabled() || !account.role().equals(request.role())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Identifiants invalides");
        }

        String token = jwtService.generate(new AuthUser(account.id(), account.email(), account.role()));
        return new LoginResponse(token,
                new UserDto(account.id(), account.firstName(), account.lastName(), account.email(), account.role()));
    }

    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal AuthUser principal) {
        List<UserDto> found = jdbc.query(
                "select id, first_name, last_name, email, role from users where id = ? and enabled = true",
                (rs, i) -> new UserDto(rs.getLong("id"), rs.getString("first_name"), rs.getString("last_name"),
                        rs.getString("email"), rs.getString("role")),
                principal.id());
        if (found.isEmpty()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Session expirée");
        }
        return found.get(0);
    }
}
