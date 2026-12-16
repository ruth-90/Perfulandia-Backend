package cl.duoc.perfulandia.usuario;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import cl.duoc.perfulandia.usuario.model.Usuario;
import cl.duoc.perfulandia.usuario.model.Usuario.RolUsuario;
import cl.duoc.perfulandia.usuario.repository.UsuarioRepository;

// Registro publico y mantenedor de usuarios, con seguridad y base H2 en memoria.
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:mantenedor_tests",
        "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
class MantenedorUsuariosTests {

    private static final String ADMIN = "admin@perfulandia.cl";
    private static final String RUTA = "/api/v1/admin/usuarios";

    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository repository;

    private final RequestPostProcessor admin = user(ADMIN).roles("ADMINISTRADOR");
    private Usuario administrador;
    private Usuario vendedor;

    @BeforeEach
    void preparar() {
        repository.deleteAll();
        administrador = guardar("11111111-1", ADMIN, RolUsuario.ADMINISTRADOR);
        vendedor = guardar("22222222-2", "vendedor@perfulandia.cl", RolUsuario.VENDEDOR);
    }

    private Usuario guardar(String rut, String correo, RolUsuario rol) {
        Usuario usuario = new Usuario();
        usuario.setRut(rut);
        usuario.setNombre("Prueba");
        usuario.setCorreo(correo);
        usuario.setRol(rol);
        usuario.setPasswordHash("hash");
        usuario.setFechaRegistro(LocalDateTime.now());
        return repository.save(usuario);
    }

    private static String json(String rut, String correo, String rol) {
        return """
                {"rut":"%s","nombre":"Ana","apellidos":"Soto","correo":"%s","password":"Clave2026"%s}
                """.formatted(rut, correo, rol == null ? "" : ",\"rol\":\"" + rol + "\"");
    }

    @ParameterizedTest
    @ValueSource(strings = {"CLIENTE", "VENDEDOR", "ADMINISTRADOR"})
    void administradorCreaCuentasDeCadaRol(String rol) throws Exception {
        mvc.perform(post(RUTA).with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content(json("1000005K", "ana@duoc.cl", rol)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value(rol));
    }

    @Test
    void registroPublicoSiempreCreaClientes() throws Exception {
        mvc.perform(post("/api/v1/usuarios/registro").contentType(MediaType.APPLICATION_JSON)
                        .content(json("1000005K", "ana@gmail.com", "ADMINISTRADOR")));
        org.junit.jupiter.api.Assertions.assertEquals(1,
                repository.findAll().stream().filter(u -> u.getRol() == RolUsuario.ADMINISTRADOR).count());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ana@hotmail.com", "ana@duoc.cl.com", "ana@perfulandia.cl"})
    void rechazaDominiosNoPermitidos(String correo) throws Exception {
        mvc.perform(post("/api/v1/usuarios/registro").contentType(MediaType.APPLICATION_JSON)
                        .content(json("1000005K", correo, null)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Solo se permiten correos")));
        mvc.perform(post(RUTA).with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content(json("1000005K", correo, "CLIENTE")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void editaOtraCuentaConservandoSuCorreoInterno() throws Exception {
        String cuerpo = """
                {"rut":"22222222-2","nombre":"Nuevo","correo":"vendedor@perfulandia.cl","rol":"CLIENTE"}
                """;
        mvc.perform(put(RUTA + "/" + vendedor.getId()).with(admin)
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Nuevo"))
                .andExpect(jsonPath("$.rol").value("CLIENTE"));
    }

    @Test
    void administradorNoModificaNiEliminaSuPropiaCuenta() throws Exception {
        mvc.perform(put(RUTA + "/" + administrador.getId()).with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("11111111-1", ADMIN, "CLIENTE")))
                .andExpect(status().isForbidden());
        mvc.perform(delete(RUTA + "/" + administrador.getId()).with(admin))
                .andExpect(status().isForbidden());
        mvc.perform(delete(RUTA + "/" + vendedor.getId()).with(admin))
                .andExpect(status().isNoContent());
    }

    @Test
    void soloElAdministradorUsaElMantenedor() throws Exception {
        mvc.perform(get(RUTA)).andExpect(status().isUnauthorized());
        mvc.perform(get(RUTA).with(user("v@duoc.cl").roles("VENDEDOR"))).andExpect(status().isForbidden());
        mvc.perform(get(RUTA).with(user("c@duoc.cl").roles("CLIENTE"))).andExpect(status().isForbidden());
        mvc.perform(get(RUTA).with(admin)).andExpect(status().isOk());
    }
}
