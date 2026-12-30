package com.bncmy.clientes.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bncmy.clientes.model.entity.RolUsuario;

public interface RolUsuarioRepository extends JpaRepository<RolUsuario, Integer> {

	Optional<RolUsuario> findByRol(String rol);
}
