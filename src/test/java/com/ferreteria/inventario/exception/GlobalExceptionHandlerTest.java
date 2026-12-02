package com.ferreteria.inventario.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        LocalValidatorFactoryBean validador = new LocalValidatorFactoryBean();
        validador.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new ControladorDePrueba())
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validador)
                .build();
    }

    @Test
    void recursoNoEncontradoResponde404() throws Exception {
        mockMvc.perform(get("/prueba/no-encontrado"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404))
                .andExpect(jsonPath("$.mensaje").value("Producto con id 99 no existe"))
                .andExpect(jsonPath("$.ruta").value("/prueba/no-encontrado"));
    }

    @Test
    void recursoDuplicadoResponde409() throws Exception {
        mockMvc.perform(get("/prueba/duplicado"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un producto con el código HER-001"));
    }

    @Test
    void reglaDeNegocioResponde422() throws Exception {
        mockMvc.perform(get("/prueba/regla"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensaje").value("Stock insuficiente"));
    }

    @Test
    void validacionDevuelveErrorPorCampo() throws Exception {
        mockMvc.perform(post("/prueba/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.nombre").value("El nombre es obligatorio"));
    }

    @Test
    void jsonMalFormadoResponde400() throws Exception {
        mockMvc.perform(post("/prueba/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{nombre"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles").doesNotExist());
    }

    @Test
    void tipoDeParametroInvalidoResponde400() throws Exception {
        mockMvc.perform(get("/prueba/numero/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El parámetro 'id' tiene un valor inválido: abc"));
    }

    @Test
    void errorInesperadoResponde500SinDetallesInternos() throws Exception {
        mockMvc.perform(get("/prueba/inesperado"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensaje").value("Ocurrió un error inesperado en el servidor"));
    }

    record PeticionDePrueba(@NotBlank(message = "El nombre es obligatorio") String nombre) {
    }

    @RestController
    static class ControladorDePrueba {

        @GetMapping("/prueba/no-encontrado")
        void noEncontrado() {
            throw RecursoNoEncontradoException.porId("Producto", 99);
        }

        @GetMapping("/prueba/duplicado")
        void duplicado() {
            throw new RecursoDuplicadoException("Ya existe un producto con el código HER-001");
        }

        @GetMapping("/prueba/regla")
        void regla() {
            throw new ReglaNegocioException("Stock insuficiente");
        }

        @PostMapping("/prueba/validar")
        void validar(@Valid @RequestBody PeticionDePrueba peticion) {
        }

        @GetMapping("/prueba/numero/{id}")
        void numero(@PathVariable("id") Long id) {
        }

        @GetMapping("/prueba/inesperado")
        void inesperado() {
            throw new IllegalStateException("detalle interno");
        }
    }
}
