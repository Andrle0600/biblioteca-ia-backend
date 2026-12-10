package com.biblioteca.presentacion.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.biblioteca.negocio.dto.RegisterRequest;
import com.biblioteca.negocio.service.AuthService;
import com.biblioteca.negocio.service.EjemplarService;
import com.biblioteca.negocio.service.LibroService;
import com.biblioteca.negocio.service.UbicacionService;
import com.biblioteca.persistencia.entity.Libro;
import com.biblioteca.persistencia.entity.Ubicacion;

/** Comprueba que @Valid rechaza los datos inválidos antes de llegar al servicio. */
class ValidacionTests {

    private static MockMvc mvcPara(Object controller) {
        LocalValidatorFactoryBean validador = new LocalValidatorFactoryBean();
        validador.afterPropertiesSet();
        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validador)
                .build();
    }

    @Test
    void libroSinTituloYConIsbnInvalidoDevuelve400ConErroresPorCampo() throws Exception {
        LibroService libroService = mock(LibroService.class);
        LibroApiController controller = new LibroApiController(libroService, mock(EjemplarService.class));

        mvcPara(controller).perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\": \"  \", \"isbn\": \"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.titulo").value("El título del libro es obligatorio"))
                .andExpect(jsonPath("$.errores.isbn").value("El ISBN debe tener 10 o 13 dígitos (puede incluir guiones)"))
                .andExpect(jsonPath("$.mensaje").value(
                        "El ISBN debe tener 10 o 13 dígitos (puede incluir guiones). El título del libro es obligatorio"));
        verify(libroService, never()).guardarLibro(any());
    }

    @Test
    void libroValidoLlegaAlServicio() throws Exception {
        LibroService libroService = mock(LibroService.class);
        Libro guardado = new Libro();
        guardado.setId(1L);
        guardado.setTitulo("Cien años de soledad");
        when(libroService.guardarLibro(any())).thenReturn(guardado);
        LibroApiController controller = new LibroApiController(libroService, mock(EjemplarService.class));

        mvcPara(controller).perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\": \"Cien años de soledad\", \"isbn\": \"978-0-307-47472-8\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo").value("Cien años de soledad"));
    }

    @Test
    void ejemplarSinCodigoDevuelve400() throws Exception {
        EjemplarService ejemplarService = mock(EjemplarService.class);
        EjemplarApiController controller = new EjemplarApiController(
                ejemplarService, mock(LibroService.class), mock(UbicacionService.class));

        mvcPara(controller).perform(post("/api/ejemplares").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"libro\": {\"id\": 1}, \"ubicacion\": {\"id\": 2}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.codigoEjemplar").value("El código del ejemplar es obligatorio"));
        verify(ejemplarService, never()).guardarEjemplar(any());
    }

    @Test
    void ubicacionSinEstanteNiPosicionDevuelve400() throws Exception {
        UbicacionService ubicacionService = mock(UbicacionService.class);
        when(ubicacionService.guardarUbicacion(any())).thenReturn(new Ubicacion());
        UbicacionApiController controller = new UbicacionApiController(ubicacionService);

        mvcPara(controller).perform(post("/api/ubicaciones").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.estante").value("El estante es obligatorio"))
                .andExpect(jsonPath("$.errores.posicion").value("La posición es obligatoria"));
        verify(ubicacionService, never()).guardarUbicacion(any());
    }

    @Test
    void registroInvalidoDevuelveTextoPlanoConLosMensajes() throws Exception {
        AuthService authService = mock(AuthService.class);
        AuthApiController controller = new AuthApiController(authService);

        String cuerpo = """
                {"dni": "123", "nombres": "Ana", "apellidos": "Pérez", "fechaNacimiento": "2000-01-15",
                 "genero": "F", "username": "ana@correo.com", "telefono": "987654321",
                 "direccion": "Av. Lima 123", "password": "123"}
                """;
        mvcPara(controller).perform(post("/api/auth/registrar").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string(
                        "El DNI debe tener 8 dígitos. La contraseña debe tener al menos 6 caracteres"));
        verify(authService, never()).registrar(any(RegisterRequest.class));
    }

    @Test
    void registroValidoComoElDelFrontendPasa() throws Exception {
        AuthService authService = mock(AuthService.class);
        when(authService.registrar(any(RegisterRequest.class))).thenReturn("Registro exitoso");
        AuthApiController controller = new AuthApiController(authService);

        String cuerpo = """
                {"dni": "12345678", "nombres": "Ana", "apellidos": "Pérez", "fechaNacimiento": "2000-01-15",
                 "genero": "F", "username": "ana@correo.com", "telefono": "987654321",
                 "direccion": "Av. Lima 123", "password": "secreta"}
                """;
        mvcPara(controller).perform(post("/api/auth/registrar").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk())
                .andExpect(content().string("Registro exitoso"));
    }
}
