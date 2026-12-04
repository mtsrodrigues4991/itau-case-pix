package com.itau.pix.auth;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Fluxo real de ponta a ponta (H2, filtros do Spring Security ligados): login, 401 sem token,
 * dono por recurso (BOLA) e documento OpenAPI.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlowIntegrationTest {

    private static final String BASE = "/api/v1/pix-keys";

    @Autowired
    private MockMvc mvc;

    private String login(String usuario, String senha) throws Exception {
        String corpo = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"" + usuario + "\",\"senha\":\"" + senha + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.token");
    }

    private static MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder req, String token) {
        return req.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private String incluirEmail(String token, String agencia, String conta) throws Exception {
        String corpo = mvc.perform(comToken(post(BASE), token).contentType(MediaType.APPLICATION_JSON)
                        .content(inclusao("u" + UUID.randomUUID().toString().substring(0, 8) + "@itau.com.br",
                                agencia, conta)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.id");
    }

    private static String inclusao(String email, String agencia, String conta) {
        return """
                {"tipoChave":"email","valorChave":"%s","tipoConta":"corrente",
                 "numeroAgencia":"%s","numeroConta":"%s","nomeCorrentista":"Fulano"}
                """.formatted(email, agencia, conta);
    }

    private static String alteracao(String agencia, String conta) {
        return """
                {"tipoConta":"poupanca","numeroAgencia":"%s","numeroConta":"%s","nomeCorrentista":"Fulano"}
                """.formatted(agencia, conta);
    }

    @Test
    @DisplayName("login devolve token Bearer, validade e as contas do usuario")
    void loginDevolveTokenEContas() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"maria\",\"senha\":\"maria123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEmSegundos").value(3600))
                .andExpect(jsonPath("$.usuario").value("maria"))
                .andExpect(jsonPath("$.contas", hasSize(4)))
                .andExpect(jsonPath("$.contas[*].numeroConta", hasItem("12345678")))
                .andExpect(jsonPath("$.token", containsString(".")));
    }

    @Test
    @DisplayName("usuarios de carga sao semeados, cada um com a sua conta PJ")
    void usuarioDeCarga() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"carga0003\",\"senha\":\"carga123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contas", hasSize(1)))
                .andExpect(jsonPath("$.contas[0].numeroAgencia").value("9000"))
                .andExpect(jsonPath("$.contas[0].numeroConta").value("90000003"));
    }

    @Test
    @DisplayName("senha errada e usuario inexistente respondem 401 com a mesma mensagem")
    void credencialInvalida() throws Exception {
        for (String corpo : new String[]{"{\"usuario\":\"maria\",\"senha\":\"errada\"}",
                "{\"usuario\":\"ninguem\",\"senha\":\"maria123\"}"}) {
            mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(corpo))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensagem").value("Usuario ou senha invalidos"));
        }
    }

    @Test
    @DisplayName("sem token, ou com token invalido, nenhuma rota de chaves responde 200")
    void semTokenNunca200() throws Exception {
        String id = UUID.randomUUID().toString();
        MockHttpServletRequestBuilder[] reqs = {
                get(BASE + "/" + id),
                get(BASE).param("tipoChave", "email"),
                post(BASE).contentType(MediaType.APPLICATION_JSON).content(inclusao("x@itau.com.br", "1234", "12345678")),
                put(BASE + "/" + id).contentType(MediaType.APPLICATION_JSON).content(alteracao("1234", "12345678")),
                delete(BASE + "/" + id)};
        for (MockHttpServletRequestBuilder req : reqs) {
            mvc.perform(req)
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensagem").value("Token ausente, invalido ou expirado"));
        }
        mvc.perform(get(BASE + "/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer nao.e.jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("token assinado com outro segredo e recusado")
    void tokenForjado() throws Exception {
        // header {"alg":"HS256"} + claims {"sub":"maria","iss":"pix"} assinado com outra chave
        String forjado = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJtYXJpYSIsImlzcyI6InBpeCJ9."
                + "Lx3Ma1Hc0q3gS6hZ2nmb0Yd5pV0p8qkQ0xH8m8vQ2aA";
        mvc.perform(get(BASE).param("tipoChave", "email").header(HttpHeaders.AUTHORIZATION, "Bearer " + forjado))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("BOLA: outro usuario nao le, nao altera e nao inativa a chave (404); o dono sim")
    void outroUsuarioNaoAcessaChave() throws Exception {
        String maria = login("maria", "maria123");
        String joao = login("joao", "joao123");
        String id = incluirEmail(maria, "1234", "12345678");

        mvc.perform(comToken(get(BASE + "/" + id), joao)).andExpect(status().isNotFound());
        mvc.perform(comToken(put(BASE + "/" + id), joao).contentType(MediaType.APPLICATION_JSON)
                .content(alteracao("5678", "11112222"))).andExpect(status().isNotFound());
        mvc.perform(comToken(delete(BASE + "/" + id), joao)).andExpect(status().isNotFound());

        mvc.perform(comToken(get(BASE + "/" + id), maria))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));
    }

    @Test
    @DisplayName("incluir ou mover chave para conta de outro usuario responde 403")
    void contaDeOutroUsuario() throws Exception {
        String maria = login("maria", "maria123");
        String joao = login("joao", "joao123");

        mvc.perform(comToken(post(BASE), joao).contentType(MediaType.APPLICATION_JSON)
                        .content(inclusao("j" + UUID.randomUUID().toString().substring(0, 8) + "@itau.com.br",
                                "1234", "12345678")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem", containsString("nao pertence ao usuario joao")));

        String id = incluirEmail(maria, "4321", "11223344");
        mvc.perform(comToken(put(BASE + "/" + id), maria).contentType(MediaType.APPLICATION_JSON)
                .content(alteracao("5678", "11112222"))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("filtros so enxergam as chaves das contas do proprio usuario")
    void filtrosPorDono() throws Exception {
        String maria = login("maria", "maria123");
        String joao = login("joao", "joao123");
        String daMaria = incluirEmail(maria, "1234", "87654321");
        String doJoao = incluirEmail(joao, "5678", "11112222");

        mvc.perform(comToken(get(BASE), joao).param("numeroAgencia", "1234").param("numeroConta", "87654321"))
                .andExpect(status().isNotFound());
        mvc.perform(comToken(get(BASE), joao).param("tipoChave", "email"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(doJoao)))
                .andExpect(jsonPath("$[*].id", not(hasItem(daMaria))));
        mvc.perform(comToken(get(BASE), maria).param("tipoChave", "email"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(daMaria)))
                .andExpect(jsonPath("$[*].id", not(hasItem(doJoao))));
    }

    @Test
    @DisplayName("documento OpenAPI e aberto e descreve o Bearer e o login")
    void openApi() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("bearerAuth")))
                .andExpect(content().string(containsString("/api/v1/auth/login")))
                .andExpect(content().string(containsString("/api/v1/pix-keys/{id}")));
    }
}
