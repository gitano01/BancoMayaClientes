package com.bncmy.clientes.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Tabla usuario de banco_maya (solo las columnas que usa este servicio).
 * El login y ultimo_inicio_sesion los administra BancoMayaAutenticacion.
 */
@Entity
@Table(name = "usuario")
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_usuario")
	private Integer idUsuario;

	@Column(name = "nombre", nullable = false, length = 250)
	private String nombre;

	@Column(name = "usuario", nullable = false, length = 50)
	private String usuario;

	/** Hash bcrypt ($2a$), compatible con pgcrypto y con BancoMayaAutenticacion. */
	@Column(name = "contrasena", nullable = false)
	private String contrasena;

	@Column(name = "correo_electronico", length = 150)
	private String correoElectronico;

	/** ACTIVO | INACTIVO | BLOQUEADO */
	@Column(name = "estatus", nullable = false, length = 20)
	private String estatus;

	@Column(name = "rol_id", nullable = false)
	private Integer rolId;

	@Column(name = "id_cliente")
	private Integer idCliente;

	public Integer getIdUsuario() {
		return idUsuario;
	}

	public void setIdUsuario(Integer idUsuario) {
		this.idUsuario = idUsuario;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getUsuario() {
		return usuario;
	}

	public void setUsuario(String usuario) {
		this.usuario = usuario;
	}

	public String getContrasena() {
		return contrasena;
	}

	public void setContrasena(String contrasena) {
		this.contrasena = contrasena;
	}

	public String getCorreoElectronico() {
		return correoElectronico;
	}

	public void setCorreoElectronico(String correoElectronico) {
		this.correoElectronico = correoElectronico;
	}

	public String getEstatus() {
		return estatus;
	}

	public void setEstatus(String estatus) {
		this.estatus = estatus;
	}

	public Integer getRolId() {
		return rolId;
	}

	public void setRolId(Integer rolId) {
		this.rolId = rolId;
	}

	public Integer getIdCliente() {
		return idCliente;
	}

	public void setIdCliente(Integer idCliente) {
		this.idCliente = idCliente;
	}

	/** Sin la contraseña, para que nunca termine en un log. */
	@Override
	public String toString() {
		return "Usuario[idUsuario=" + idUsuario + ", usuario=" + usuario + ", idCliente=" + idCliente + "]";
	}
}
