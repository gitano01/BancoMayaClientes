package com.bncmy.clientes.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bncmy.clientes.model.entity.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, Integer>, JpaSpecificationExecutor<Cliente> {

	/** Igual que el índice único ux_cliente_correo: sin distinguir mayúsculas. */
	@Query("select count(c) > 0 from Cliente c where lower(c.correoElectronico) = lower(:correo)")
	boolean existeCorreo(@Param("correo") String correo);
}
