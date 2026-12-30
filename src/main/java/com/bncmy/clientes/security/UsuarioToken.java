package com.bncmy.clientes.security;

import java.util.List;

/** Quién hace la petición, según los claims del JWT de BancoMayaAutenticacion. */
public record UsuarioToken(Integer idUsuario, String usuario, String rol, List<String> permisos) {
}
