package com.bncmy.clientes.model.dto;

import java.time.LocalDate;

import com.bncmy.clientes.model.entity.Cliente;

/** Cliente tal como lo regresan GET /api/v1/clientes y GET /api/v1/clientes/{id}. */
public record ClienteResponse(
		Integer idCliente,
		String nombre,
		String apellidoPaterno,
		String apellidoMaterno,
		String direccion,
		String colonia,
		String municipio,
		String estado,
		String codigoPostal,
		String telefono,
		String correoElectronico,
		String estatus,
		LocalDate fechaAlta,
		LocalDate fechaBaja,
		Integer idSucursal,
		Integer idEmpleado) {

	public static ClienteResponse de(Cliente c) {
		return new ClienteResponse(c.getIdCliente(), c.getNombre(), c.getApellidoPaterno(), c.getApellidoMaterno(),
				c.getDireccion(), c.getColonia(), c.getMunicipio(), c.getEstado(), c.getCodigoPostal(),
				c.getTelefono(), c.getCorreoElectronico(), c.getEstatus(), c.getFechaAlta(), c.getFechaBaja(),
				c.getIdSucursal(), c.getIdEmpleado());
	}
}
