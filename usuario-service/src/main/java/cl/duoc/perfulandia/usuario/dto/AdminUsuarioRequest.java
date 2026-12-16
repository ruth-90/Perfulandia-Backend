package cl.duoc.perfulandia.usuario.dto;

import java.time.LocalDate;

import cl.duoc.perfulandia.usuario.model.Usuario.RolUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// =============================================
// DTO DEL MANTENEDOR DE USUARIOS (SOLO ADMINISTRADOR)
// Tiene los campos del registro y ademas el rol. Se mantiene separado del
// registro publico para que nadie pueda asignarse un rol al registrarse.
// =============================================
public record AdminUsuarioRequest(

        @NotBlank(message = "El RUT es obligatorio.")
        @Size(max = 12, message = "El RUT no puede superar los 12 caracteres.")
        String rut,

        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 50, message = "El nombre no puede superar los 50 caracteres.")
        String nombre,

        // El dominio se valida en el servicio: una cuenta interna puede
        // conservar su correo actual aunque tenga otro dominio.
        @NotBlank(message = "El correo es obligatorio.")
        @Email(message = "Ingresa un correo válido.")
        @Size(max = 100, message = "El correo no puede superar los 100 caracteres.")
        String correo,

        @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres.")
        String password,

        @Size(max = 20)
        String telefono,

        @Size(max = 255)
        String direccion,

        @Size(max = 100)
        String region,

        @Size(max = 100)
        String comuna,

        @Size(max = 100, message = "Los apellidos no pueden superar los 100 caracteres.")
        String apellidos,

        LocalDate fechaNacimiento,

        // Si se omite: CLIENTE al crear y sin cambios al editar.
        RolUsuario rol

) {
    public RegistroUsuarioRequest datos() {
        return new RegistroUsuarioRequest(rut, nombre, correo, password, telefono,
                direccion, region, comuna, apellidos, fechaNacimiento);
    }
}
