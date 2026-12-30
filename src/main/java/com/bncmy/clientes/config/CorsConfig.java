package com.bncmy.clientes.config;

import java.util.Arrays;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

@Configuration
public class CorsConfig {

	/**
	 * Orígenes permitidos (propiedad cors.origenes, separados por coma).
	 * Es un filtro: responde el preflight OPTIONS antes de que pase por el JwtInterceptor.
	 */
	@Bean
	public CorsFilter corsFilter(@Value("${cors.origenes}") String origenes) {
		CorsConfiguration config = new CorsConfiguration();
		Arrays.stream(origenes.split(","))
				.map(String::trim)
				.filter(o -> !o.isEmpty())
				.forEach(config::addAllowedOrigin);
		config.addAllowedHeader("*");
		config.addAllowedMethod("*");
		config.addExposedHeader("Location");
		config.setMaxAge(3600L);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);
		return new CorsFilter(source);
	}
}
