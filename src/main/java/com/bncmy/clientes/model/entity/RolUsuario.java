package com.bncmy.clientes.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Catálogo roles_usuario (solo lectura en este servicio). */
@Entity
@Table(name = "roles_usuario")
public class RolUsuario {

	@Id
	@Column(name = "id_rol")
	private Integer idRol;

	@Column(name = "rol", nullable = false, length = 30)
	private String rol;

	public Integer getIdRol() {
		return idRol;
	}

	public String getRol() {
		return rol;
	}
}
