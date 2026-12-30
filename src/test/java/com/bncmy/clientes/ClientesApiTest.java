package com.bncmy.clientes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.fusionauth.jwt.domain.JWT;
import io.fusionauth.jwt.hmac.HMACSigner;

/**
 * Pruebas de punta a punta contra la BD banco_maya (necesita DB_PASSWORD).
 * Cada prueba corre en una transacción que se revierte al final: no deja datos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClientesApiTest {

	private static final String URL = "/api/v1/clientes";

	@Autowired
	private MockMvc mvc;
	@Autowired
	private JdbcTemplate jdbc;
	@Autowired
	private ObjectMapper json;

	@Value("${jwt.secret}")
	private String secreto;
	@Value("${jwt.emisor}")
	private String emisor;

	/** acocom (CLIENTE) de banco_maya_datos_prueba.sql */
	private int idUsuarioAna;
	private int idClienteAna;
	private int idOtroCliente;

	@BeforeEach
	void datosDePrueba() {
		Map<String, Object> ana = jdbc.queryForMap("select id_usuario, id_cliente from usuario where usuario = 'acocom'");
		idUsuarioAna = (Integer) ana.get("id_usuario");
		idClienteAna = (Integer) ana.get("id_cliente");
		idOtroCliente = jdbc.queryForObject("select min(id_cliente) from cliente where id_cliente <> ?", Integer.class, idClienteAna);
	}

	// ---------------------------------------------------------------- registro

	private static Map<String, Object> registro(String usuario, String correoLogin, String correoCliente) {
		return Map.of(
				"datosPersonales", Map.of(
						"nombre", "  Pedro  ", "apellidoPaterno", "Canché", "apellidoMaterno", "",
						"direccion", "Calle 10 #20", "colonia", "Centro", "municipio", "Mérida", "estado", "Yucatán",
						"codigoPostal", "97000", "telefono", "9991234567", "correoElectronico", correoCliente),
				"credenciales", Map.of(
						"usuario", usuario, "contrasena", " Clave ñ 123 ", "correoElectronico", correoLogin));
	}

	private MvcResult registrar(Object cuerpo, int esperado) throws Exception {
		return mvc.perform(post(URL + "/registro").contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(cuerpo)))
				.andExpect(status().is(esperado))
				.andReturn();
	}

	@Test
	void registroCreaClienteYUsuarioCliente() throws Exception {
		MvcResult r = registrar(registro("pedro.canche", "pedro.login@correo.test", "pedro@correo.test"), 201);
		Map<?, ?> cuerpo = json.readValue(r.getResponse().getContentAsString(), Map.class);
		int idCliente = (Integer) cuerpo.get("idCliente");
		int idUsuario = (Integer) cuerpo.get("idUsuario");
		assertThat(r.getResponse().getHeader("Location")).endsWith(URL + "/" + idCliente);

		Map<String, Object> cliente = jdbc.queryForMap("select * from cliente where id_cliente = ?", idCliente);
		assertThat(cliente.get("nombre")).isEqualTo("Pedro"); // recortado
		assertThat(cliente.get("apellido_materno")).isNull(); // "" -> null
		assertThat(cliente.get("estatus")).isEqualTo("ACTIVO");
		assertThat(cliente.get("id_sucursal")).isNull();
		assertThat(cliente.get("correo_electronico")).isEqualTo("pedro@correo.test");

		Map<String, Object> usuario = jdbc.queryForMap(
				"select u.*, r.rol from usuario u join roles_usuario r on r.id_rol = u.rol_id where id_usuario = ?", idUsuario);
		assertThat(usuario.get("rol")).isEqualTo("CLIENTE");
		assertThat(usuario.get("id_cliente")).isEqualTo(idCliente);
		assertThat(usuario.get("nombre")).isEqualTo("Pedro Canché");
		assertThat(usuario.get("correo_electronico")).isEqualTo("pedro.login@correo.test");
		String hash = (String) usuario.get("contrasena");
		assertThat(hash).startsWith("$2a$");
		assertThat(new BCryptPasswordEncoder().matches(" Clave ñ 123 ", hash)).isTrue(); // contraseña sin recortar
		// pgcrypto (lo que usa la BD) también reconoce el hash
		assertThat(jdbc.queryForObject("select crypt(?, ?) = ?", Boolean.class, " Clave ñ 123 ", hash, hash)).isTrue();
	}

	@Test
	void registroRechazaUsuarioRepetidoSinImportarMayusculas() throws Exception {
		mvc.perform(post(URL + "/registro").contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(registro("ADMIN", "nuevo1@correo.test", "nuevo1c@correo.test"))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.reasonPhrase").value(containsString("nombre de usuario ya está en uso")))
				.andExpect(jsonPath("$.errores['credenciales.usuario']").exists());
	}

	@Test
	void registroRechazaCorreoDeLoginRepetido() throws Exception {
		String correo = jdbc.queryForObject("select upper(correo_electronico) from usuario where usuario = 'lpech'", String.class);
		mvc.perform(post(URL + "/registro").contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(registro("nuevo.dos", correo, "nuevo2c@correo.test"))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.reasonPhrase").value(containsString("correo para iniciar sesión")))
				.andExpect(jsonPath("$.errores['credenciales.correoElectronico']").exists());
	}

	@Test
	void registroRechazaCorreoDeClienteRepetido() throws Exception {
		String correo = jdbc.queryForObject("select correo_electronico from cliente where id_cliente = ?", String.class, idClienteAna);
		mvc.perform(post(URL + "/registro").contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(registro("nuevo.tres", "nuevo3@correo.test", correo))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.reasonPhrase").value(containsString("registrado como cliente")))
				.andExpect(jsonPath("$.errores['datosPersonales.correoElectronico']").exists());
	}

	@Test
	void registroValidaCamposComoLaBD() throws Exception {
		Map<String, Object> malo = Map.of(
				"datosPersonales", Map.of("nombre", "   ", "apellidoPaterno", "Pérez", "direccion", "x", "colonia", "x",
						"municipio", "x", "estado", "x", "codigoPostal", "123", "telefono", "99912", "correoElectronico", "sin-arroba"),
				"credenciales", Map.of("usuario", "ab", "contrasena", "corta", "correoElectronico", "a@b.c"));
		mvc.perform(post(URL + "/registro").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(malo)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores['datosPersonales.nombre']").exists())
				.andExpect(jsonPath("$.errores['datosPersonales.codigoPostal']").value("El código postal debe tener 5 dígitos"))
				.andExpect(jsonPath("$.errores['datosPersonales.telefono']").exists())
				.andExpect(jsonPath("$.errores['datosPersonales.correoElectronico']").exists())
				.andExpect(jsonPath("$.errores['credenciales.usuario']").exists())
				.andExpect(jsonPath("$.errores['credenciales.contrasena']").exists())
				.andExpect(jsonPath("$.errores['credenciales.correoElectronico']").exists());
	}

	@Test
	void registroConJsonInvalido() throws Exception {
		mvc.perform(post(URL + "/registro").contentType(MediaType.APPLICATION_JSON).content("{no es json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.reasonPhrase").value("El cuerpo de la solicitud no es un JSON válido"));
	}

	// ---------------------------------------------------------------- token y roles

	private String token(int idUsuario, String usuario, String rol, ZonedDateTime expira, String emisorToken, String secretoToken) {
		JWT jwt = new JWT().setIssuer(emisorToken).setSubject(usuario)
				.setIssuedAt(ZonedDateTime.now()).setExpiration(expira)
				.addClaim("idUsuario", idUsuario).addClaim("rol", rol).addClaim("permisos", List.of("INICIAR_SESION"));
		return "Bearer " + JWT.getEncoder().encode(jwt, HMACSigner.newSHA256Signer(secretoToken));
	}

	private String token(int idUsuario, String usuario, String rol) {
		return token(idUsuario, usuario, rol, ZonedDateTime.now().plusMinutes(30), emisor, secreto);
	}

	@Test
	void listaSinTokenOConTokenMaloEs401() throws Exception {
		mvc.perform(get(URL)).andExpect(status().isUnauthorized()).andExpect(header().string("WWW-Authenticate", "Bearer"));
		mvc.perform(get(URL).header("Authorization", "Basic abc")).andExpect(status().isUnauthorized());
		mvc.perform(get(URL).header("Authorization", "Bearer basura")).andExpect(status().isUnauthorized());
		mvc.perform(get(URL).header("Authorization", token(1, "admin", "ADMIN", ZonedDateTime.now().plusMinutes(5), emisor, "otro-secreto-cualquiera-de-prueba")))
				.andExpect(status().isUnauthorized());
		mvc.perform(get(URL).header("Authorization", token(1, "admin", "ADMIN", ZonedDateTime.now().plusMinutes(5), "OTRO EMISOR", secreto)))
				.andExpect(status().isUnauthorized());
		mvc.perform(get(URL).header("Authorization", token(1, "admin", "ADMIN", ZonedDateTime.now().minusMinutes(1), emisor, secreto)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.reasonPhrase").value(containsString("expiró")));
	}

	@Test
	void listaSoloParaAdminYEmpleado() throws Exception {
		mvc.perform(get(URL).header("Authorization", token(idUsuarioAna, "acocom", "CLIENTE")))
				.andExpect(status().isForbidden());
		mvc.perform(get(URL).header("Authorization", token(1, "admin", "ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));
		mvc.perform(get(URL).header("Authorization", token(2, "lpech", "EMPLEADO")))
				.andExpect(status().isOk());
	}

	@Test
	void listaFiltraSinAcentosNiMayusculas() throws Exception {
		String nombreAna = jdbc.queryForObject("select apellido_paterno from cliente where id_cliente = ?", String.class, idClienteAna);
		mvc.perform(get(URL).param("nombre", nombreAna.toUpperCase()).header("Authorization", token(1, "admin", "ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].idCliente").value(org.hamcrest.Matchers.hasItem(idClienteAna)));
		mvc.perform(get(URL).param("nombre", "hernandez").header("Authorization", token(1, "admin", "ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].apellidoPaterno").value("Hernández"));
		mvc.perform(get(URL).param("nombre", "zzz-nadie").header("Authorization", token(1, "admin", "ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0))); // lista vacía, no un objeto
		mvc.perform(get(URL).param("estatus", "raro").header("Authorization", token(1, "admin", "ADMIN")))
				.andExpect(status().isBadRequest());
	}

	@Test
	void detalleRespetaPermisos() throws Exception {
		mvc.perform(get(URL + "/" + idClienteAna).header("Authorization", token(1, "admin", "ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.idCliente").value(idClienteAna));
		mvc.perform(get(URL + "/" + idClienteAna).header("Authorization", token(idUsuarioAna, "acocom", "CLIENTE")))
				.andExpect(status().isOk());
		mvc.perform(get(URL + "/" + idOtroCliente).header("Authorization", token(idUsuarioAna, "acocom", "CLIENTE")))
				.andExpect(status().isForbidden());
		mvc.perform(get(URL + "/999999").header("Authorization", token(1, "admin", "ADMIN")))
				.andExpect(status().isNotFound());
		mvc.perform(get(URL + "/abc").header("Authorization", token(1, "admin", "ADMIN")))
				.andExpect(status().isBadRequest());
		mvc.perform(get(URL + "/no/existe").header("Authorization", token(1, "admin", "ADMIN")))
				.andExpect(status().isNotFound());
	}

	@Test
	void swaggerEsPublico() throws Exception {
		mvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/api/v1/clientes/registro']").exists())
				.andExpect(jsonPath("$.info.title").value(endsWith("Clientes")));
	}
}
