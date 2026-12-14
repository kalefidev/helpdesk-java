package dev.kalefi.helpdesk.seguranca;

import dev.kalefi.helpdesk.usuario.UsuarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final Duration VALIDADE = Duration.ofHours(8);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwt;

    public AuthController(UsuarioRepository usuarios, PasswordEncoder encoder, JwtEncoder jwt) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public record Login(@NotBlank String login, @NotBlank String senha) {
    }

    public record Token(String token, Instant expiraEm, String papel) {
    }

    @PostMapping("/login")
    public Token login(@Valid @RequestBody Login req) {
        var usuario = usuarios.findById(req.login())
                .filter(u -> encoder.matches(req.senha(), u.getSenhaHash()))
                .orElseThrow(() -> new BadCredentialsException("Login ou senha inválidos"));
        Instant agora = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer("helpdesk-api")
                .subject(usuario.getLogin())
                .issuedAt(agora)
                .expiresAt(agora.plus(VALIDADE))
                .claim("papel", usuario.getPapel().name())
                .build();
        String token = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new Token(token, claims.getExpiresAt(), usuario.getPapel().name());
    }
}
