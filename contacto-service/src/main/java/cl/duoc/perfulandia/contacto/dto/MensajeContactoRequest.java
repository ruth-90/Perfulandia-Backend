
package cl.duoc.perfulandia.contacto.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// =============================================
// PERFULANDIA - MICROSERVICIO DE CONTACTO
// DTO PARA RECIBIR MENSAJES DESDE REACT
// Las reglas son las mismas del formulario de Contacto del frontend.
// =============================================

public record MensajeContactoRequest(

    // NOMBRE OBLIGATORIO
    @NotBlank(message = "El nombre es obligatorio.")
    @Size(
        max = 100,
        message = "El nombre no puede superar los 100 caracteres."
    )
    String nombre,

    // CORREO OPCIONAL: FORMATO VÁLIDO Y SOLO DOMINIOS PERMITIDOS
    @Email(message = "El correo electrónico no es válido.")
    @Size(
        max = 100,
        message = "El correo no puede superar los 100 caracteres."
    )
    @Pattern(
        regexp = "^$|^[^@\\s]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com)$",
        flags = Pattern.Flag.CASE_INSENSITIVE,
        message = "Solo se permiten correos @duoc.cl, @profesor.duoc.cl o @gmail.com."
    )
    String correo,

    // MENSAJE OBLIGATORIO
    @NotBlank(message = "El comentario es obligatorio.")
    @Size(
        max = 500,
        message = "El comentario no puede superar los 500 caracteres."
    )
    String comentario

) {
}
