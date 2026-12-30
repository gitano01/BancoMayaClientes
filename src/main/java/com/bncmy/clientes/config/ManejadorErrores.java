package com.bncmy.clientes.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.bncmy.clientes.model.exception.ErrorNegocio;
import com.bncmy.clientes.model.exception.RespuestaError;

import jakarta.servlet.http.HttpServletRequest;

/** Convierte las excepciones en respuestas JSON RespuestaError (nunca se manda el stack trace). */
@RestControllerAdvice
public class ManejadorErrores {

	private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

	@ExceptionHandler(ErrorNegocio.class)
	public ResponseEntity<RespuestaError> errorNegocio(ErrorNegocio e, HttpServletRequest request) {
		ResponseEntity.BodyBuilder respuesta = ResponseEntity.status(e.getStatus());
		if (e.getStatus() == HttpStatus.UNAUTHORIZED) {
			respuesta.header(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
		}
		return respuesta.body(conUri(e.getError(), request));
	}

	/** 400 de Bean Validation: regresa todos los campos con error y el primero como mensaje. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<RespuestaError> validacion(MethodArgumentNotValidException e, HttpServletRequest request) {
		Map<String, String> errores = new LinkedHashMap<>();
		e.getBindingResult().getFieldErrors()
				.forEach(f -> errores.putIfAbsent(f.getField(), f.getDefaultMessage()));
		String primero = errores.values().stream().findFirst().orElse("Datos inválidos");
		RespuestaError error = new RespuestaError(HttpStatus.BAD_REQUEST, "Operacion Fallida", primero);
		error.setErrores(errores);
		return ResponseEntity.badRequest().body(conUri(error, request));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<RespuestaError> cuerpoIlegible(HttpServletRequest request) {
		return respuesta(HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud no es un JSON válido", request);
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<RespuestaError> parametroInvalido(MethodArgumentTypeMismatchException e,
			HttpServletRequest request) {
		return respuesta(HttpStatus.BAD_REQUEST, "El valor de '" + e.getName() + "' no es válido", request);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<RespuestaError> noEncontrado(HttpServletRequest request) {
		return respuesta(HttpStatus.NOT_FOUND, "Recurso no encontrado", request);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<RespuestaError> metodoNoPermitido(HttpServletRequest request) {
		return respuesta(HttpStatus.METHOD_NOT_ALLOWED, "Método HTTP no permitido para este recurso", request);
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<RespuestaError> tipoNoSoportado(HttpServletRequest request) {
		return respuesta(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Envía el cuerpo como application/json", request);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<RespuestaError> errorInterno(Exception e, HttpServletRequest request) {
		log.error("Error no controlado en {} {}", request.getMethod(), request.getRequestURI(), e);
		return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor", request);
	}

	private static ResponseEntity<RespuestaError> respuesta(HttpStatus status, String mensaje, HttpServletRequest request) {
		return ResponseEntity.status(status).body(conUri(new RespuestaError(status, "Operacion Fallida", mensaje), request));
	}

	private static RespuestaError conUri(RespuestaError error, HttpServletRequest request) {
		error.setUri(request.getRequestURI());
		return error;
	}
}
