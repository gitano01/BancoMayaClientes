package com.bncmy.clientes.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo de POST /api/v1/clientes/registro (pantalla "Registrarse" del front).
 * Las reglas reflejan las restricciones de la BD (banco_maya_v5_validaciones.sql) y las del formulario.
 * Los textos se recortan al construir el objeto, antes de validarse; la contraseña no.
 */
public record RegistroClienteRequest(
		@NotNull(message = "Faltan los datos personales") @Valid DatosPersonales datosPersonales,
		@NotNull(message = "Faltan los datos de inicio de sesión") @Valid Credenciales credenciales) {

	/** Mismo patrón que los CHECK *_correo_formato de la BD. */
	public static final String CORREO = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$";
	/** Mismo patrón que el CHECK usuario_usuario_formato de la BD. */
	public static final String USUARIO = "^[A-Za-z0-9._]{4,50}$";

	/** Datos que van a la tabla cliente. */
	public record DatosPersonales(
			@NotBlank(message = "El nombre es obligatorio")
			@Size(max = 80, message = "El nombre admite máximo 80 caracteres")
			String nombre,

			@NotBlank(message = "El apellido paterno es obligatorio")
			@Size(max = 80, message = "El apellido paterno admite máximo 80 caracteres")
			String apellidoPaterno,

			@Size(max = 80, message = "El apellido materno admite máximo 80 caracteres")
			String apellidoMaterno,

			@NotBlank(message = "La dirección es obligatoria")
			@Size(max = 200, message = "La dirección admite máximo 200 caracteres")
			String direccion,

			@NotBlank(message = "La colonia es obligatoria")
			@Size(max = 100, message = "La colonia admite máximo 100 caracteres")
			String colonia,

			@NotBlank(message = "El municipio es obligatorio")
			@Size(max = 100, message = "El municipio admite máximo 100 caracteres")
			String municipio,

			@NotBlank(message = "El estado es obligatorio")
			@Size(max = 80, message = "El estado admite máximo 80 caracteres")
			String estado,

			@NotBlank(message = "El código postal es obligatorio")
			@Pattern(regexp = "\\d{5}", message = "El código postal debe tener 5 dígitos")
			String codigoPostal,

			@NotBlank(message = "El teléfono es obligatorio")
			@Pattern(regexp = "\\d{10}", message = "El teléfono debe tener 10 dígitos")
			String telefono,

			@NotBlank(message = "El correo electrónico es obligatorio")
			@Size(max = 150, message = "El correo electrónico admite máximo 150 caracteres")
			@Pattern(regexp = CORREO, message = "El correo electrónico no tiene un formato válido")
			String correoElectronico) {

		public DatosPersonales {
			nombre = recortar(nombre);
			apellidoPaterno = recortar(apellidoPaterno);
			apellidoMaterno = recortar(apellidoMaterno);
			direccion = recortar(direccion);
			colonia = recortar(colonia);
			municipio = recortar(municipio);
			estado = recortar(estado);
			codigoPostal = recortar(codigoPostal);
			telefono = recortar(telefono);
			correoElectronico = recortar(correoElectronico);
		}
	}

	/** Datos que van a la tabla usuario (rol CLIENTE). */
	public record Credenciales(
			@NotBlank(message = "El usuario es obligatorio")
			@Pattern(regexp = USUARIO,
					message = "El usuario debe tener de 4 a 50 caracteres: letras, números, punto o guion bajo")
			String usuario,

			@NotNull(message = "La contraseña es obligatoria")
			@Size(min = 8, max = 72, message = "La contraseña debe tener de 8 a 72 caracteres")
			String contrasena,

			@NotBlank(message = "El correo para iniciar sesión es obligatorio")
			@Size(max = 150, message = "El correo para iniciar sesión admite máximo 150 caracteres")
			@Pattern(regexp = CORREO, message = "El correo para iniciar sesión no tiene un formato válido")
			String correoElectronico) {

		public Credenciales {
			usuario = recortar(usuario);
			correoElectronico = recortar(correoElectronico);
			// la contraseña se respeta tal cual: los espacios pueden ser parte de ella
		}

		/** Nunca imprimir la contraseña. */
		@Override
		public String toString() {
			return "Credenciales[usuario=" + usuario + ", contrasena=****, correoElectronico=" + correoElectronico + "]";
		}
	}

	/** Quita espacios de los extremos; una cadena vacía se vuelve null. */
	static String recortar(String valor) {
		if (valor == null) return null;
		String r = valor.strip();
		return r.isEmpty() ? null : r;
	}
}
