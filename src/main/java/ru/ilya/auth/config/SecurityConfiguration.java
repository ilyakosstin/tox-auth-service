package ru.ilya.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import java.security.KeyStore;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.oauth2.server.authorization.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfiguration {

    @Value("${app.coffee-origin}")
    private String coffeeOrigin;

    @Value("${spring.security.oauth2.authorizationserver.issuer}")
    private String issuer;

    @Bean
    RSAKey signingKey(@Value("${app.signing-store}") String filename,
                      @Value("${app.signing-password}") String password) throws Exception {
        KeyStore store = KeyStore.getInstance("PKCS12");
        try (var input = Files.newInputStream(Path.of(filename))) {
            store.load(input, password.toCharArray());
        }
        var certificate = store.getCertificate("tox-auth");
        var key = (RSAPrivateKey) store.getKey("tox-auth", password.toCharArray());
        return new RSAKey.Builder((RSAPublicKey) certificate.getPublicKey())
                .privateKey(key)
                .keyID(com.nimbusds.jose.util.Base64URL.encode(
                        java.security.MessageDigest.getInstance("SHA-256")
                                .digest(certificate.getPublicKey().getEncoded())).toString())
                .build();
    }

    @Bean
    JWKSource<SecurityContext> jwkSource(RSAKey key) {
        return (selector, context) -> selector.select(new JWKSet(key));
    }

    @Bean
    JwtDecoder jwtDecoder(RSAKey key) throws Exception {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }

    private void configureCsrf(HttpSecurity http) {
        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(tokenRepository())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                );
    }

    private void configureLoginFormAuthEntrypoint(HttpSecurity http) {
        http
                .exceptionHandling(exceptions -> exceptions
                        .defaultAuthenticationEntryPointFor(
                                new LoginUrlAuthenticationEntryPoint(issuer + "/login"),
                                new MediaTypeRequestMatcher(MediaType.TEXT_HTML) // for browsers only
                        )
                );
    }

    @Bean
    public CookieCsrfTokenRepository tokenRepository() {
        return CookieCsrfTokenRepository.withHttpOnlyFalse();
    }

    @Bean
    @Order(1)
    public SecurityFilterChain authorizationServerSecurityFilterChain(HttpSecurity http) {
        OAuth2AuthorizationServerConfigurer configurer = new OAuth2AuthorizationServerConfigurer();

        http.securityMatcher(configurer.getEndpointsMatcher());

        http.with(configurer, (server) ->
                server.oidc(Customizer.withDefaults()));

        http.authorizeHttpRequests(auth ->
                auth.anyRequest().authenticated()
        );

        configureLoginFormAuthEntrypoint(http);
        configureCsrf(http);

        http.cors(Customizer.withDefaults());

        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http) {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/register", "/api/password/reset/request",
                                "/api/password/reset", "/api/email/confirm", "/api/email/confirm/request").permitAll()
                        .requestMatchers("/api/csrf").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/account")
                        .access((authentication, context) -> {
                            var principal = authentication.get();
                            if (principal instanceof JwtAuthenticationToken bearer) {
                                var token = bearer.getToken();
                                return new AuthorizationDecision(
                                        token.getAudience().contains("tox-auth-api")
                                                && "user".equals(token.getClaimAsString("token_use"))
                                                && bearer.getAuthorities().stream()
                                                    .anyMatch(a -> a.getAuthority().equals("SCOPE_account.read")));
                            }
                            return new AuthorizationDecision(
                                    principal instanceof UsernamePasswordAuthenticationToken
                                            && principal.isAuthenticated());
                        })
                        .requestMatchers(HttpMethod.GET, "/api/account/*/avatar").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/account/by-username", "/api/account/populate")
                        .access((authentication, context) -> {
                            var principal = authentication.get();
                            if (principal instanceof JwtAuthenticationToken bearer) {
                                return new AuthorizationDecision(
                                        bearer.getToken().getAudience().contains("tox-auth-api")
                                                && bearer.getAuthorities().stream().anyMatch(a ->
                                                    List.of("SCOPE_account.read", "SCOPE_account.lookup").contains(a.getAuthority())));
                            }
                            return new AuthorizationDecision(false);
                        })
                        .requestMatchers(HttpMethod.GET, "/api/account/*").permitAll()
                        .anyRequest().access((authentication, context) -> new AuthorizationDecision(
                                authentication.get() instanceof UsernamePasswordAuthenticationToken session
                                        && session.isAuthenticated()))
                )
                .formLogin(login -> login
                        .loginProcessingUrl("/spring/login")
                        .defaultSuccessUrl("/account/settings", false)
                        .failureUrl("/login?error=1")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .deleteCookies("TOX_SESSION")
                        .permitAll()
                )
                .cors(Customizer.withDefaults());

        http
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                );

        configureCsrf(http);
        http.oauth2ResourceServer(resource -> resource.jwt(Customizer.withDefaults()));

        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(coffeeOrigin));
        config.setAllowedMethods(List.of("*"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    OAuth2TokenCustomizer<JwtEncodingContext> idTokenCustomizer() {
        return context -> {
            String clientId = context.getRegisteredClient().getClientId();
            if (OidcParameterNames.ID_TOKEN.equals(context.getTokenType().getValue())) {
                context.getClaims().claim("userid", context.getPrincipal().getName());
            }
            if (!OAuth2TokenType.ACCESS_TOKEN.equals(context.getTokenType())) return;

            if ("coffeetox-backend".equals(clientId)
                    && AuthorizationGrantType.CLIENT_CREDENTIALS.equals(context.getAuthorizationGrantType())) {
                context.getClaims().audience(List.of("tox-auth-api")).claim("token_use", "service");
            }
            if ("coffeetox-web".equals(clientId)
                    && AuthorizationGrantType.AUTHORIZATION_CODE.equals(context.getAuthorizationGrantType())) {
                context.getClaims()
                        .subject(context.getPrincipal().getName())
                        .audience(List.of("coffeetox-api", "tox-auth-api"))
                        .claim("token_use", "user");
            }
        };
    }
}
