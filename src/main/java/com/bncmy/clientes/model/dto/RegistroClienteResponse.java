package com.bncmy.clientes.model.dto;

/** Respuesta 201 de POST /api/v1/clientes/registro. */
public record RegistroClienteResponse(Integer idCliente, Integer idUsuario) {
}
