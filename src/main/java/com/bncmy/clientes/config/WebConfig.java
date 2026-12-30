package com.bncmy.clientes.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.bncmy.clientes.security.JwtInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	/** Público: el autorregistro (quien se registra todavía no tiene sesión). Swagger no está bajo /api. */
	static final String REGISTRO = "/api/v1/clientes/registro";

	private final JwtInterceptor jwtInterceptor;

	public WebConfig(JwtInterceptor jwtInterceptor) {
		this.jwtInterceptor = jwtInterceptor;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(jwtInterceptor)
				.addPathPatterns("/api/**")
				.excludePathPatterns(REGISTRO);
	}
}
