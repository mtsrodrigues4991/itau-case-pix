package com.itau.pix.auth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Com PIX_AUTH_ENABLED=false a API volta a ser aberta, como antes do login (cenarios antigos sem token). */
@SpringBootTest(properties = {
        "pix.auth.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:pixdb_aberto;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthDisabledIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("sem token, qualquer conta semeada pode ser usada")
    void apiAberta() throws Exception {
        String corpo = """
                {"tipoChave":"email","valorChave":"aberto@itau.com.br","tipoConta":"corrente",
                 "numeroAgencia":"5678","numeroConta":"11112222","nomeCorrentista":"Fulano"}
                """;
        mvc.perform(post("/api/v1/pix-keys").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists());
        mvc.perform(get("/api/v1/pix-keys").param("numeroAgencia", "5678").param("numeroConta", "11112222"))
                .andExpect(status().isOk());
    }
}
