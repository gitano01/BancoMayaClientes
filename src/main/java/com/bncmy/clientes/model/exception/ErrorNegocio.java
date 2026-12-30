package com.bncmy.clientes.model.exception;

import org.springframework.http.HttpStatus;

/** Error esperado del negocio; ManejadorErrores lo convierte en RespuestaError con su código HTTP. */
public class ErrorNegocio extends Exception {

	private static final long serialVersionUID = 1L;

	private final transient RespuestaError error;
	private final HttpStatus status;

	public ErrorNegocio(HttpStatus status, String reasonPhrase) {
		super(reasonPhrase);
		this.status = status;
		this.error = new RespuestaError(status, "Operacion Fallida", reasonPhrase);
	}

	/** Error ligado a un campo del cuerpo (ej. "credenciales.usuario"): va también en "errores". */
	public ErrorNegocio(HttpStatus status, String reasonPhrase, String campo) {
		this(status, reasonPhrase);
		this.error.setErrores(java.util.Map.of(campo, reasonPhrase));
	}

	public RespuestaError getError() {
		return error;
	}

	public HttpStatus getStatus() {
		return status;
	}
}
