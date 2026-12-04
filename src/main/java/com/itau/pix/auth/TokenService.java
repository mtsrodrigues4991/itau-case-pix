package com.itau.pix.auth;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/** Emite o JWT (HS256) do login. A validacao fica com o resource server do Spring Security. */
@Service
public class TokenService {

    static final String ISSUER = "pix";

    private final JwtEncoder encoder;
    private final PixAuthProperties props;
    private final Clock clock;

    public TokenService(JwtEncoder encoder, PixAuthProperties props, Clock clock) {
        this.encoder = encoder;
        this.props = props;
        this.clock = clock;
    }

    public String emitir(String usuario, List<ContaRef> contas) {
        Instant agora = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(usuario)
                .issuedAt(agora)
                .expiresAt(agora.plus(props.jwtTtl()))
                .claim("contas", contas.stream().map(ContaRef::compacta).toList())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
