package com.bncmy.clientes.model.exception;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import org.springframework.http.HttpStatus;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Cuerpo JSON de los errores. Mismo formato que BancoMayaAutenticacion
 * (code, description, businessMessage, reasonPhrase, uri, timeStamp) más "errores" por campo en los 400.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RespuestaError {

	private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ");

	private final String code;
	private final String description;
	private final String businessMessage;
	private final String reasonPhrase;
	private String uri;
	private final String timeStamp;
	/** Campo -> mensaje (solo errores de validación). */
	private Map<String, String> errores;

	public RespuestaError(HttpStatus status, String businessMessage, String reasonPhrase) {
		this.code = String.valueOf(status.value());
		this.description = status.getReasonPhrase();
		this.businessMessage = businessMessage;
		this.reasonPhrase = reasonPhrase;
		this.timeStamp = OffsetDateTime.now().format(FORMATO_FECHA);
	}

	public String getCode() {
		return code;
	}

	public String getDescription() {
		return description;
	}

	public String getBusinessMessage() {
		return businessMessage;
	}

	public String getReasonPhrase() {
		return reasonPhrase;
	}

	public String getUri() {
		return uri;
	}

	public void setUri(String uri) {
		this.uri = uri;
	}

	public String getTimeStamp() {
		return timeStamp;
	}

	public Map<String, String> getErrores() {
		return errores;
	}

	public void setErrores(Map<String, String> errores) {
		this.errores = errores;
	}
}
