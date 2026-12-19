package com.vacances.api_gateway.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Date;
import java.util.List;
import java.util.Set;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    // methode "*" = toutes les méthodes ; roles vides = tout utilisateur authentifié
    private record Regle(String methode, String chemin, boolean publique, Set<String> roles) {
    }

    private static Regle publique(String m, String c) {
        return new Regle(m, c, true, Set.of());
    }

    private static Regle authentifie(String m, String c) {
        return new Regle(m, c, false, Set.of());
    }

    private static Regle roles(String m, String c, String... roles) {
        return new Regle(m, c, false, Set.of(roles));
    }

    // La première règle qui correspond est appliquée
    private static final List<Regle> REGLES = List.of(
            authentifie("*", "/api/auth/me"),
            authentifie("*", "/api/auth/me/**"),
            publique("*", "/api/auth/**"),
            roles("GET", "/api/annonces/gestion", "ADMIN", "AGENT"),
            publique("GET", "/api/annonces/**"),
            publique("GET", "/api/avis/**"),
            publique("GET", "/api/logements/**"),
            publique("GET", "/api/equipements/**"),
            roles("POST", "/api/users/proprietaire", "ADMIN", "AGENT"),
            roles("GET", "/api/users/*", "ADMIN", "AGENT"),
            roles("*", "/api/users/**", "ADMIN"),
            roles("GET", "/api/agences/**", "ADMIN", "AGENT"),
            roles("GET", "/api/agences/**", "ADMIN", "AGENT"),
            roles("*", "/api/agences/**", "ADMIN"),
            roles("GET", "/api/proprietaires/par-utilisateur/**", "ADMIN", "AGENT", "PROPRIETAIRE"),
            roles("*", "/api/proprietaires/**", "ADMIN", "AGENT"),
            roles("*", "/api/logements/**", "ADMIN", "AGENT"),
            roles("*", "/api/equipements/**", "ADMIN", "AGENT"),
            roles("*", "/api/annonces/**", "ADMIN", "AGENT"),
            roles("PUT", "/api/avis/**", "CLIENT"),
            roles("DELETE", "/api/avis/**", "CLIENT", "ADMIN"),
            roles("POST", "/api/avis/**", "CLIENT"),
            authentifie("*", "/api/reservations/**"),
            authentifie("*", "/api/sejours/**"),
            roles("POST", "/api/paiements/**", "ADMIN"),
            authentifie("*", "/api/paiements/**"),
            roles("POST", "/api/notifications/**", "ADMIN"),
            authentifie("*", "/api/notifications/**")
    );

    private final AntPathMatcher matcher = new AntPathMatcher();
    private final MACVerifier verifier;

    public JwtAuthenticationFilter(@Value("${jwt.secret}") String secret) {
        try {
            this.verifier = new MACVerifier(secret.getBytes(StandardCharsets.UTF_8));
        } catch (JOSEException e) {
            throw new IllegalStateException("Clé JWT invalide (32 caractères minimum)", e);
        }
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest requete = exchange.getRequest();
        String chemin = requete.getURI().getPath();
        String methode = requete.getMethod().name();

        // Les en-têtes d'identité ne doivent jamais provenir du client
        ServerHttpRequest.Builder builder = requete.mutate().headers(h -> {
            h.remove("X-User-Id");
            h.remove("X-User-Email");
            h.remove("X-User-Role");
        });

        Regle regle = trouverRegle(methode, chemin);
        if (regle.publique()) {
            return chain.filter(exchange.mutate().request(builder.build()).build());
        }

        String auth = requete.getHeaders().getFirst("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            return refuser(exchange, HttpStatus.UNAUTHORIZED, "Jeton manquant");
        }

        JWTClaimsSet claims;
        String role;
        try {
            claims = verifier(auth.substring(7));
            role = claims.getStringClaim("role");
        } catch (ParseException | JOSEException e) {
            return refuser(exchange, HttpStatus.UNAUTHORIZED, "Jeton invalide ou expiré");
        }

        if (!regle.roles().isEmpty() && !regle.roles().contains(role)) {
            return refuser(exchange, HttpStatus.FORBIDDEN, "Accès refusé pour votre rôle");
        }

        ServerHttpRequest transmise = builder
                .header("X-User-Id", String.valueOf(claims.getClaim("userId")))
                .header("X-User-Email", claims.getSubject())
                .header("X-User-Role", role)
                .build();
        return chain.filter(exchange.mutate().request(transmise).build());
    }

    private JWTClaimsSet verifier(String token) throws ParseException, JOSEException {
        SignedJWT jwt = SignedJWT.parse(token);
        if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm())) {
            throw new JOSEException("Algorithme non accepté");
        }
        if (!jwt.verify(verifier)) {
            throw new JOSEException("Signature invalide");
        }
        JWTClaimsSet claims = jwt.getJWTClaimsSet();
        Date expiration = claims.getExpirationTime();
        if (expiration == null || expiration.before(new Date())) {
            throw new JOSEException("Jeton expiré");
        }
        return claims;
    }

    private Regle trouverRegle(String methode, String chemin) {
        for (Regle r : REGLES) {
            boolean methodeOk = r.methode().equals("*") || r.methode().equals(methode);
            if (methodeOk && matcher.match(r.chemin(), chemin)) {
                return r;
            }
        }
        return authentifie("*", "/**");
    }

    private Mono<Void> refuser(ServerWebExchange exchange, HttpStatus statut, String message) {
        exchange.getResponse().setStatusCode(statut);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] corps = ("{\"erreur\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(corps);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -1;
    }
}