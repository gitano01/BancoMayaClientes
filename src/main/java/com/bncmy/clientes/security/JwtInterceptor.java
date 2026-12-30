package com.bncmy.clientes.security;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import com.bncmy.clientes.model.exception.ErrorNegocio;

import io.fusionauth.jwt.JWTExpiredException;
import io.fusionauth.jwt.Verifier;
import io.fusionauth.jwt.domain.JWT;
import io.fusionauth.jwt.hmac.HMACVerifier;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Valida el JWT (Authorization: Bearer ...) que emite BancoMayaAutenticacion:
 * firma HMAC-SHA256 con el secreto compartido, emisor y vencimiento.
 * Deja al usuario en el atributo {@link #ATRIBUTO} y revisa {@link RolesPermitidos}.
 * Los errores (ErrorNegocio) los convierte ManejadorErrores en JSON 401/403.
 * El preflight CORS (OPTIONS) lo responde CorsFilter antes de llegar aquí.
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

	public static final String ATRIBUTO = "usuarioToken";
	private static final String BEARER = "Bearer ";

	private final Verifier verifier;
	private final String emisor;

	public JwtInterceptor(@Value("${jwt.secret}") String secreto, @Value("${jwt.emisor}") String emisor) {
		this.verifier = HMACVerifier.newVerifier(secreto);
		this.emisor = emisor;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws ErrorNegocio {
		if (!(handler instanceof HandlerMethod metodo)) {
			return true; // recursos estáticos: no aplica
		}

		String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (authorization == null || !authorization.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
			throw new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Falta el token de acceso (Authorization: Bearer)");
		}

		JWT jwt;
		try {
			jwt = JWT.getDecoder().decode(authorization.substring(BEARER.length()).trim(), verifier);
		} catch (JWTExpiredException e) {
			throw new ErrorNegocio(HttpStatus.UNAUTHORIZED, "La sesión expiró; vuelve a iniciar sesión");
		} catch (RuntimeException e) {
			// firma inválida, formato incorrecto, algoritmo distinto, etc.
			throw new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Token de acceso inválido");
		}
		if (!emisor.equals(jwt.issuer)) {
			throw new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Token de acceso inválido");
		}

		UsuarioToken usuario = aUsuario(jwt);
		request.setAttribute(ATRIBUTO, usuario);

		RolesPermitidos roles = metodo.getMethodAnnotation(RolesPermitidos.class);
		if (roles == null) roles = metodo.getBeanType().getAnnotation(RolesPermitidos.class);
		if (roles != null && !Arrays.asList(roles.value()).contains(usuario.rol())) {
			throw new ErrorNegocio(HttpStatus.FORBIDDEN, "Tu rol no tiene acceso a esta información");
		}
		return true;
	}

	private static UsuarioToken aUsuario(JWT jwt) throws ErrorNegocio {
		Map<String, Object> claims = jwt.getOtherClaims();
		if (!(claims.get("idUsuario") instanceof Number id) || !(claims.get("rol") instanceof String rol)) {
			throw new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Token de acceso inválido");
		}
		List<String> permisos = claims.get("permisos") instanceof List<?> lista
				? lista.stream().map(String::valueOf).toList()
				: List.of();
		return new UsuarioToken(id.intValue(), jwt.subject, rol, permisos);
	}
}
