package apap.ti._6.simbg_2106638173_be.config;

import apap.ti._6.simbg_2106638173_be.dto.responses.BaseResponse;
import apap.ti._6.simbg_2106638173_be.exceptions.RoleAccessDeniedException;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.StringUtils;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class SecurityConfig {

	private static final String UNAUTHORIZED_MESSAGE = "Unauthorized. silakan login terlebih dahulu";
	private static final String INVALID_TOKEN_MESSAGE = "Token tidak valid. silakan login kembali";
	private static final String EXPIRED_TOKEN_MESSAGE = "Token kedaluwarsa. silakan login kembali";
	private static final OAuth2Error EXPIRED_TOKEN = new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, EXPIRED_TOKEN_MESSAGE, null);

	@Bean
	JwtDecoder jwtDecoder(@Value("${app.auth.jwt-secret}") String secret) {
		byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
		if (secret.isBlank() || secretBytes.length < 32) {
			throw new IllegalArgumentException("JWT_SECRET wajib diisi dan minimal 32 byte UTF-8");
		}

		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(new SecretKeySpec(secretBytes, "HmacSHA256"))
				.macAlgorithm(MacAlgorithm.HS256)
				.build();
		JwtClaimValidator<Instant> expiryPresentValidator = new JwtClaimValidator<>(JwtClaimNames.EXP, Objects::nonNull);
		OAuth2TokenValidator<Jwt> notExpiredValidator = jwt -> {
			if (jwt.getExpiresAt() == null || Instant.now().isBefore(jwt.getExpiresAt())) {
				return OAuth2TokenValidatorResult.success();
			}
			return OAuth2TokenValidatorResult.failure(EXPIRED_TOKEN);
		};
		JwtClaimValidator<String> subjectValidator = new JwtClaimValidator<>(JwtClaimNames.SUB, StringUtils::hasText);
		JwtClaimValidator<Object> roleValidator = new JwtClaimValidator<>("role",
				role -> role instanceof String text && StringUtils.hasText(text));
		OAuth2TokenValidator<Jwt> kepalaSppgDapurValidator = jwt -> {
			Object dapurId = jwt.getClaim("dapurId");
			if (!"KEPALA_SPPG".equals(jwt.getClaim("role")) || dapurId instanceof String text && StringUtils.hasText(text)) {
				return OAuth2TokenValidatorResult.success();
			}
			return OAuth2TokenValidatorResult.failure(
					new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, INVALID_TOKEN_MESSAGE, null));
		};
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(expiryPresentValidator, notExpiredValidator,
				subjectValidator, roleValidator, kepalaSppgDapurValidator));
		return decoder;
	}

	@Bean
	SecurityFilterChain publicSecurityFilterChain(HttpSecurity http, ObjectMapper objectMapper, JwtDecoder jwtDecoder) {
		AuthenticationEntryPoint unauthorized = (request, response, exception) -> {
			if (!(exception instanceof OAuth2AuthenticationException)) {
				response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
				writeError(objectMapper, response, HttpStatus.UNAUTHORIZED, UNAUTHORIZED_MESSAGE);
				return;
			}

			String message = INVALID_TOKEN_MESSAGE;
			if (exception.getCause() instanceof JwtValidationException invalid && invalid.getErrors().contains(EXPIRED_TOKEN)) {
				message = EXPIRED_TOKEN_MESSAGE;
			}
			response.setHeader(HttpHeaders.WWW_AUTHENTICATE,
					"Bearer error=\"invalid_token\", error_description=\"" + message + "\"");
			writeError(objectMapper, response, HttpStatus.UNAUTHORIZED, message);
		};

		JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();
		jwtConverter.setJwtGrantedAuthoritiesConverter(
				jwt -> List.of(new SimpleGrantedAuthority("ROLE_" + jwt.getClaimAsString("role"))));

		return http.cors(Customizer.withDefaults())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.csrf(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.logout(AbstractHttpConfigurer::disable)
				.exceptionHandling(exceptions -> exceptions
						.authenticationEntryPoint(unauthorized)
						.accessDeniedHandler((request, response, exception) ->
								writeError(objectMapper, response, HttpStatus.FORBIDDEN, RoleAccessDeniedException.MESSAGE)))
				.oauth2ResourceServer(resourceServer -> resourceServer
						.authenticationEntryPoint(unauthorized)
						.jwt(jwt -> jwt.decoder(jwtDecoder).jwtAuthenticationConverter(jwtConverter)))
				.authorizeHttpRequests(requests -> requests
						.requestMatchers("/docs", "/swagger-ui/**", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
						.requestMatchers(HttpMethod.POST, "/anggaran", "/anggaran/*/komponen", "/invoice", "/invoice/*/payment")
						.hasAnyRole("ADMIN", "KOORDINATOR_BGN")
						.requestMatchers(HttpMethod.PUT, "/anggaran/*/komponen/*").hasAnyRole("ADMIN", "KOORDINATOR_BGN")
						.requestMatchers(HttpMethod.POST, "/claim", "/claim/*/item", "/claim/*/item/*/bukti").hasAnyRole("ADMIN", "KEPALA_SPPG")
						.requestMatchers(HttpMethod.DELETE, "/claim/*/item/*/bukti/*").hasAnyRole("ADMIN", "KEPALA_SPPG")
						.requestMatchers(HttpMethod.PUT, "/claim/*", "/claim/*/item/*").hasAnyRole("ADMIN", "KEPALA_SPPG")
						.requestMatchers("/invoice/statistik").hasAnyRole("ADMIN", "KOORDINATOR_BGN")
						.requestMatchers(HttpMethod.POST, "/denda").hasAnyRole("ADMIN", "KOORDINATOR_BGN")
						.requestMatchers(HttpMethod.PATCH, "/denda/*/status").hasAnyRole("ADMIN", "KOORDINATOR_BGN")
						.requestMatchers("/insiden/**", "/denda/**").hasAnyRole("ADMIN", "KOORDINATOR_BGN", "OPERATOR_SEKOLAH")
						.requestMatchers("/sekolah/**", "/home", "/anggaran/**", "/claim/**", "/invoice/**", "/pesanan/**")
						.hasAnyRole("ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG")
						.anyRequest().authenticated())
				.build();
	}

	private static void writeError(ObjectMapper objectMapper, HttpServletResponse response, HttpStatus status,
			String message) throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);

		BaseResponse<Void> body = BaseResponse.<Void>builder()
				.status(status.value())
				.message(message)
				.timestamp(OffsetDateTime.now())
				.data(null)
				.build();
		objectMapper.writeValue(response.getOutputStream(), body);
	}
}
