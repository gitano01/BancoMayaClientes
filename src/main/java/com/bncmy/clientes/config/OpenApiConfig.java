package com.bncmy.clientes.config;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

/** Swagger UI: http://localhost:8081/bancoMaya/swagger-ui.html */
@Configuration
@OpenAPIDefinition(info = @Info(
		title = "Banco Maya - Clientes",
		version = "v1",
		description = "Registro de clientes (público) y consulta de clientes (con token de BancoMayaAutenticacion)."))
@SecurityScheme(name = OpenApiConfig.BEARER, type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {

	public static final String BEARER = "bearerAuth";
}
