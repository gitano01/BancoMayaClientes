package com.bncmy.clientes.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.bncmy.clientes.config.OpenApiConfig;
import com.bncmy.clientes.model.dto.ClienteResponse;
import com.bncmy.clientes.model.dto.RegistroClienteRequest;
import com.bncmy.clientes.model.dto.RegistroClienteResponse;
import com.bncmy.clientes.model.exception.ErrorNegocio;
import com.bncmy.clientes.security.JwtInterceptor;
import com.bncmy.clientes.security.RolesPermitidos;
import com.bncmy.clientes.security.UsuarioToken;
import com.bncmy.clientes.service.ClientesService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/clientes")
@Tag(name = "Clientes")
public class ClientesController {

	private final ClientesService servicio;

	public ClientesController(ClientesService servicio) {
		this.servicio = servicio;
	}

	@Operation(summary = "Autorregistro de cliente (público)",
			description = "Crea el cliente y su usuario con rol CLIENTE en una sola transacción.")
	@ApiResponse(responseCode = "201", description = "Registrado")
	@ApiResponse(responseCode = "400", description = "Datos inválidos (incluye 'errores' por campo)")
	@ApiResponse(responseCode = "409", description = "Usuario o correo ya registrado")
	@PostMapping("/registro")
	public ResponseEntity<RegistroClienteResponse> registrar(@Valid @RequestBody RegistroClienteRequest solicitud)
			throws ErrorNegocio {
		RegistroClienteResponse registrado = servicio.registrar(solicitud);
		URI ubicacion = ServletUriComponentsBuilder.fromCurrentContextPath()
				.path("/api/v1/clientes/{id}").buildAndExpand(registrado.idCliente()).toUri();
		return ResponseEntity.created(ubicacion).body(registrado);
	}

	@Operation(summary = "Lista de clientes (ADMIN, EMPLEADO)", security = @SecurityRequirement(name = OpenApiConfig.BEARER))
	@ApiResponse(responseCode = "200", description = "Lista (vacía si no hay coincidencias)")
	@ApiResponse(responseCode = "401", description = "Sin token, token inválido o vencido")
	@ApiResponse(responseCode = "403", description = "El rol no tiene acceso")
	@RolesPermitidos({ "ADMIN", "EMPLEADO" })
	@GetMapping
	public List<ClienteResponse> listar(
			@Parameter(description = "Parte del nombre o apellidos (sin distinguir mayúsculas ni acentos)")
			@RequestParam(required = false) String nombre,
			@Parameter(description = "ACTIVO | INACTIVO | BAJA") @RequestParam(required = false) String estatus)
			throws ErrorNegocio {
		return servicio.listar(nombre, estatus);
	}

	@Operation(summary = "Un cliente (ADMIN y EMPLEADO: cualquiera; CLIENTE: solo el suyo)",
			security = @SecurityRequirement(name = OpenApiConfig.BEARER))
	@ApiResponse(responseCode = "200", description = "Cliente")
	@ApiResponse(responseCode = "401", description = "Sin token, token inválido o vencido")
	@ApiResponse(responseCode = "403", description = "No puede ver a ese cliente")
	@ApiResponse(responseCode = "404", description = "No existe")
	@RolesPermitidos({ "ADMIN", "EMPLEADO", "CLIENTE" })
	@GetMapping("/{id}")
	public ClienteResponse obtener(@PathVariable int id,
			@Parameter(hidden = true) @RequestAttribute(JwtInterceptor.ATRIBUTO) UsuarioToken quien)
			throws ErrorNegocio {
		return servicio.obtener(id, quien);
	}
}
