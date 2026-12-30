package com.bncmy.clientes.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bncmy.clientes.model.entity.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

	/** Igual que el índice único ux_usuario_usuario: sin distinguir mayúsculas. */
	@Query("select count(u) > 0 from Usuario u where lower(u.usuario) = lower(:usuario)")
	boolean existeUsuario(@Param("usuario") String usuario);

	/** Igual que el índice único ux_usuario_correo: sin distinguir mayúsculas. */
	@Query("select count(u) > 0 from Usuario u where lower(u.correoElectronico) = lower(:correo)")
	boolean existeCorreo(@Param("correo") String correo);
}
