package com.bncmy.clientes.service;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bncmy.clientes.model.dto.ClienteResponse;
import com.bncmy.clientes.model.dto.RegistroClienteRequest;
import com.bncmy.clientes.model.dto.RegistroClienteRequest.Credenciales;
import com.bncmy.clientes.model.dto.RegistroClienteRequest.DatosPersonales;
import com.bncmy.clientes.model.dto.RegistroClienteResponse;
import com.bncmy.clientes.model.entity.Cliente;
import com.bncmy.clientes.model.entity.Usuario;
import com.bncmy.clientes.model.exception.ErrorNegocio;
import com.bncmy.clientes.repository.ClienteRepository;
import com.bncmy.clientes.repository.RolUsuarioRepository;
import com.bncmy.clientes.repository.UsuarioRepository;
import com.bncmy.clientes.security.UsuarioToken;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;

@Service
public class ClientesService {

	private static final Logger log = LoggerFactory.getLogger(ClientesService.class);

	static final String MSG_USUARIO_EN_USO = "El nombre de usuario ya está en uso. Elige otro.";
	static final String MSG_CORREO_LOGIN_EN_USO = "El correo para iniciar sesión ya está registrado.";
	static final String MSG_CORREO_CLIENTE_EN_USO = "El correo electrónico ya está registrado como cliente.";

	/** Campos del cuerpo de registro, para que el front sepa qué paso corregir. */
	static final String CAMPO_USUARIO = "credenciales.usuario";
	static final String CAMPO_CORREO_LOGIN = "credenciales.correoElectronico";
	static final String CAMPO_CORREO_CLIENTE = "datosPersonales.correoElectronico";

	private static final Set<String> ESTATUS = Set.of("ACTIVO", "INACTIVO", "BAJA");

	private final ClienteRepository clientes;
	private final UsuarioRepository usuarios;
	private final RolUsuarioRepository roles;
	private final ZoneId zona;
	private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

	public ClientesService(ClienteRepository clientes, UsuarioRepository usuarios, RolUsuarioRepository roles,
			@Value("${app.zona-horaria:America/Mexico_City}") String zona) {
		this.clientes = clientes;
		this.usuarios = usuarios;
		this.roles = roles;
		this.zona = ZoneId.of(zona);
	}

	/**
	 * Autorregistro: crea el cliente (sin sucursal ni empleado; se asignan al abrir su primera cuenta)
	 * y su usuario con rol CLIENTE, en una sola transacción.
	 * rollbackFor: ErrorNegocio es checked y, sin esto, Spring haría commit de lo ya insertado.
	 */
	@Transactional(rollbackFor = ErrorNegocio.class)
	public RegistroClienteResponse registrar(RegistroClienteRequest solicitud) throws ErrorNegocio {
		DatosPersonales dp = solicitud.datosPersonales();
		Credenciales cr = solicitud.credenciales();

		// BCrypt solo usa los primeros 72 bytes: con acentos 72 caracteres pueden ser más bytes
		if (cr.contrasena().getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "La contraseña es demasiado larga; usa menos caracteres especiales.");
		}
		if (cr.contrasena().isBlank()) {
			throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "La contraseña no puede ser solo espacios.");
		}

		// Avisos claros antes de insertar; los índices únicos de la BD cubren las carreras
		if (usuarios.existeUsuario(cr.usuario())) throw new ErrorNegocio(HttpStatus.CONFLICT, MSG_USUARIO_EN_USO, CAMPO_USUARIO);
		if (usuarios.existeCorreo(cr.correoElectronico())) throw new ErrorNegocio(HttpStatus.CONFLICT, MSG_CORREO_LOGIN_EN_USO, CAMPO_CORREO_LOGIN);
		if (clientes.existeCorreo(dp.correoElectronico())) throw new ErrorNegocio(HttpStatus.CONFLICT, MSG_CORREO_CLIENTE_EN_USO, CAMPO_CORREO_CLIENTE);

		Integer rolCliente = roles.findByRol("CLIENTE")
				.orElseThrow(() -> new ErrorNegocio(HttpStatus.INTERNAL_SERVER_ERROR,
						"No existe el rol CLIENTE en la base de datos"))
				.getIdRol();

		try {
			Cliente cliente = new Cliente();
			cliente.setNombre(dp.nombre());
			cliente.setApellidoPaterno(dp.apellidoPaterno());
			cliente.setApellidoMaterno(dp.apellidoMaterno());
			cliente.setDireccion(dp.direccion());
			cliente.setColonia(dp.colonia());
			cliente.setMunicipio(dp.municipio());
			cliente.setEstado(dp.estado());
			cliente.setCodigoPostal(dp.codigoPostal());
			cliente.setTelefono(dp.telefono());
			cliente.setCorreoElectronico(dp.correoElectronico());
			cliente.setEstatus("ACTIVO");
			cliente.setFechaAlta(LocalDate.now(zona));
			clientes.saveAndFlush(cliente);

			Usuario usuario = new Usuario();
			usuario.setNombre(Stream.of(dp.nombre(), dp.apellidoPaterno(), dp.apellidoMaterno())
					.filter(Objects::nonNull).collect(Collectors.joining(" ")));
			usuario.setUsuario(cr.usuario());
			usuario.setContrasena(bcrypt.encode(cr.contrasena()));
			usuario.setCorreoElectronico(cr.correoElectronico());
			usuario.setEstatus("ACTIVO");
			usuario.setRolId(rolCliente);
			usuario.setIdCliente(cliente.getIdCliente());
			usuarios.saveAndFlush(usuario);

			log.info("Cliente registrado: idCliente={}, usuario='{}'", cliente.getIdCliente(), usuario.getUsuario());
			return new RegistroClienteResponse(cliente.getIdCliente(), usuario.getIdUsuario());
		} catch (DataIntegrityViolationException e) {
			// Otro registro con el mismo dato entró entre la validación y el insert
			String detalle = String.valueOf(e.getMostSpecificCause().getMessage());
			if (detalle.contains("ux_usuario_usuario")) throw new ErrorNegocio(HttpStatus.CONFLICT, MSG_USUARIO_EN_USO, CAMPO_USUARIO);
			if (detalle.contains("ux_usuario_correo")) throw new ErrorNegocio(HttpStatus.CONFLICT, MSG_CORREO_LOGIN_EN_USO, CAMPO_CORREO_LOGIN);
			if (detalle.contains("ux_cliente_correo")) throw new ErrorNegocio(HttpStatus.CONFLICT, MSG_CORREO_CLIENTE_EN_USO, CAMPO_CORREO_CLIENTE);
			throw e;
		}
	}

	/** Lista con filtros opcionales: nombre (sin distinguir mayúsculas ni acentos) y estatus. */
	@Transactional(readOnly = true)
	public List<ClienteResponse> listar(String nombre, String estatus) throws ErrorNegocio {
		String estatusFiltro = (estatus == null || estatus.isBlank()) ? null : estatus.strip().toUpperCase(Locale.ROOT);
		if (estatusFiltro != null && !ESTATUS.contains(estatusFiltro)) {
			throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "El estatus debe ser ACTIVO, INACTIVO o BAJA");
		}
		String nombreFiltro = (nombre == null || nombre.isBlank()) ? null : sinAcentos(nombre.strip());

		Specification<Cliente> filtro = (root, query, cb) -> {
			List<Predicate> condiciones = new ArrayList<>();
			if (nombreFiltro != null) {
				Expression<String> completo = cb.concat(cb.concat(cb.concat(cb.concat(
						root.<String>get("nombre"), " "), root.<String>get("apellidoPaterno")), " "),
						cb.coalesce(root.<String>get("apellidoMaterno"), ""));
				Expression<String> normalizado = cb.function("translate", String.class, cb.lower(completo),
						cb.literal("áéíóúüñ"), cb.literal("aeiouun"));
				condiciones.add(cb.like(normalizado, "%" + escaparLike(nombreFiltro) + "%", '\\'));
			}
			if (estatusFiltro != null) {
				condiciones.add(cb.equal(root.get("estatus"), estatusFiltro));
			}
			return cb.and(condiciones.toArray(Predicate[]::new));
		};

		return clientes.findAll(filtro, Sort.by("apellidoPaterno", "apellidoMaterno", "nombre")).stream()
				.map(ClienteResponse::de)
				.toList();
	}

	/** ADMIN y EMPLEADO ven cualquier cliente; un CLIENTE solo a sí mismo. */
	@Transactional(readOnly = true)
	public ClienteResponse obtener(int idCliente, UsuarioToken quien) throws ErrorNegocio {
		if ("CLIENTE".equals(quien.rol())) {
			Integer propio = usuarios.findById(quien.idUsuario()).map(Usuario::getIdCliente).orElse(null);
			if (!Integer.valueOf(idCliente).equals(propio)) {
				throw new ErrorNegocio(HttpStatus.FORBIDDEN, "Solo puedes consultar tus propios datos");
			}
		}
		return clientes.findById(idCliente)
				.map(ClienteResponse::de)
				.orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "No existe el cliente " + idCliente));
	}

	/** Minúsculas y sin acentos (mismo criterio que el translate() de la consulta). */
	static String sinAcentos(String texto) {
		return Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
	}

	/** Para que % y _ escritos por el usuario se busquen literalmente. */
	static String escaparLike(String texto) {
		return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}
}
