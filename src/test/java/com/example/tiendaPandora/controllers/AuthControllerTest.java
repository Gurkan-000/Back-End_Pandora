
package com.example.tiendaPandora.controllers;

import com.example.tiendaPandora.entities.Usuario;
import com.example.tiendaPandora.entities.enums.Rol;
import com.example.tiendaPandora.repositories.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final String correo = "prueba@pandora.com";
    private final String contrasena = "Password123!";

    @BeforeEach
    void setUp() {

        Usuario usuario = Usuario.builder()
                .nombre("Usuario")
                .apellido("Prueba")
                .correo(correo)
                .contrasena(passwordEncoder.encode(contrasena))
                .rol(Rol.CLIENTE)
                .correoVerificado(true)
                .build();

        usuarioRepository.save(usuario);
    }

    @Test
    void iniciarSesion_CredencialesCorrectas_Retorna200() throws Exception {

        String request = """
                {
                    "correo": "prueba@pandora.com",
                    "contrasena": "Password123!"
                }
                """;

        mockMvc.perform(post("/api/auth/iniciarSesion")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("accessToken"))
                .andExpect(cookie().exists("refreshToken"));
    }

    @Test
    void iniciarSesion_CredencialesIncorrectas_Retorna401() throws Exception {

        String request = """
                {
                    "correo": "prueba@pandora.com",
                    "contrasena": "PasswordIncorrecta"
                }
                """;

        mockMvc.perform(post("/api/auth/iniciarSesion")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigoHttp").value(401));
    }
}

