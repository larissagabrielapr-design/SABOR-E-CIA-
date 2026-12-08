package br.com.saborecia;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.Base64;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("avaliacao")
class FluxoPedidoTest {
    private static EmbeddedPostgres banco;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcClient jdbc;

    @DynamicPropertySource
    static void propriedades(DynamicPropertyRegistry props) throws IOException {
        banco = EmbeddedPostgres.builder().start();
        props.add("spring.datasource.url", () -> banco.getJdbcUrl("postgres", "postgres"));
        props.add("spring.datasource.username", () -> "postgres");
        props.add("sabor.jwt-key", () -> Base64.getEncoder().encodeToString(new byte[32]));
    }

    @AfterAll static void fechar() throws IOException {
        if (banco != null) banco.close();
    }

    private String token(ResultActions result) throws Exception {
        return "Bearer " + json.readTree(result.andReturn().getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void clienteCriaPedidoConfirmadoAutomaticamenteEGerenciaCancela() throws Exception {
        mvc.perform(get("/api/cardapio")).andExpect(status().isOk()).andExpect(jsonPath("$.page.totalElements").value(14));
        String endereco = """
            {"rua":"Rua Teste","numero":"123","bairro":"Centro","cidade":"São Paulo","cep":"01001000"}
            """;
        String cadastro = """
            {"nome":"Cliente Teste","email":"cliente@email.test","senha":"senha-segura","telefone":"11999999999","endereco":%s}
            """.formatted(endereco);
        String cliente = token(mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(cadastro))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.usuario.senha").doesNotExist()));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(cadastro))
            .andExpect(status().isConflict());
        mvc.perform(get("/api/admin/pedidos").header("Authorization", cliente)).andExpect(status().isForbidden());

        String pedido = """
            {"endereco":%s,"pagamento":"PIX","cupom":"SABOR10","itens":[{"pratoId":1,"quantidade":2,"observacoes":"Sem alho"}]}
            """.formatted(endereco);
        var resposta = mvc.perform(post("/api/pedidos").contentType(MediaType.APPLICATION_JSON)
            .header("Authorization", cliente).content(pedido))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("CONFIRMADO"))
            .andExpect(jsonPath("$.total").value(176.4)).andReturn();
        String id = json.readTree(resposta.getResponse().getContentAsString()).get("numero").asText();

        String admin = token(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"email":"admin@email.com","senha":"senha123"}
                """)).andExpect(status().isOk()));
        assertThat(jdbc.sql("select sum(quantidade) from estoque_movimentacao where tipo='SAIDA' and pedido_id=?")
            .param(Long.parseLong(id)).query(java.math.BigDecimal.class).single()).isEqualByComparingTo("480");
        mvc.perform(patch("/api/admin/pedidos/" + id + "/cancelar").contentType(MediaType.APPLICATION_JSON)
            .header("Authorization", admin).content("""
                {"motivo":"Teste de estorno"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELADO"));
        mvc.perform(get("/api/pedidos/" + id + "/status").header("Authorization", cliente))
            .andExpect(status().isOk()).andExpect(jsonPath("$.timeline.length()").value(3));
        assertThat(jdbc.sql("select sum(quantidade) from estoque_movimentacao where tipo='ESTORNO' and pedido_id=?")
            .param(Long.parseLong(id)).query(java.math.BigDecimal.class).single()).isEqualByComparingTo("480");
    }

    @Test
    void administraCardapioEquipeEstoqueECompras() throws Exception {
        String admin = token(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"email":"admin@email.com","senha":"senha123"}
                """)).andExpect(status().isOk()));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
            .andExpect(jsonPath("$.components.securitySchemes.jwt.scheme").value("bearer"));
        mvc.perform(get("/api/admin/pratos/1/custo").header("Authorization",admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$.custo").value(8.4));
        mvc.perform(get("/api/admin/dashboard/vendas").header("Authorization",admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(7));

        long fornecedor = id(mvc.perform(post("/api/admin/fornecedores").header("Authorization",admin)
            .contentType(MediaType.APPLICATION_JSON).content("""
                {"razaoSocial":"Fornecedor de Teste","cnpj":"04.252.011/0001-10","telefone":"11900000000","email":"teste@email.test"}
                """)).andExpect(status().isCreated()));
        mvc.perform(post("/api/admin/fornecedores/" + fornecedor + "/catalogo").header("Authorization",admin)
            .contentType(MediaType.APPLICATION_JSON).content("""
                {"ingredienteId":7,"preco":50,"unidade":"KG"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.precoPadrao").value(0.05));
        mvc.perform(get("/api/admin/cotacao/7").header("Authorization",admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].fornecedorId").value(fornecedor));
        var resultado = mvc.perform(post("/api/admin/compras").header("Authorization",admin)
            .contentType(MediaType.APPLICATION_JSON).content("""
                {"fornecedorId":%s,"itens":[{"ingredienteId":7,"quantidade":1000}]}
                """.formatted(fornecedor))).andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(50));
        var compra = json.readTree(resultado.andReturn().getResponse().getContentAsString());
        String caminho = "/api/admin/compras/" + compra.get("id").asLong();
        String lote = """
            {"lotes":[{"itemId":%s,"lote":"TESTE","validade":"2027-11-01"}]}
            """.formatted(compra.get("itens").get(0).get("id").asLong());
        mvc.perform(post(caminho + "/enviar").header("Authorization",admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ENVIADO"));
        mvc.perform(post(caminho + "/receber").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON).content(lote))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RECEBIDO"));
        mvc.perform(post(caminho + "/receber").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON).content(lote))
            .andExpect(status().isUnprocessableEntity());
        assertThat(jdbc.sql("select custo_unitario from ingrediente where id=7")
            .query(java.math.BigDecimal.class).single()).isEqualByComparingTo("0.05");
        mvc.perform(get("/api/admin/estoque/movimentacao").header("Authorization",admin).param("ingrediente","7"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].lote").value("TESTE"));

        long usuario = id(mvc.perform(post("/api/admin/usuarios").header("Authorization",admin)
            .contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Cozinheiro de teste","email":"cozinha@email.test","senha":"senha-segura","perfil":"COZINHEIRO","ativo":true}
                """)).andExpect(status().isCreated()));
        String cozinheiro = token(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"email":"cozinha@email.test","senha":"senha-segura"}
                """)).andExpect(status().isOk()));
        mvc.perform(get("/api/admin/fornecedores").header("Authorization",cozinheiro)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/pedidos").header("Authorization",cozinheiro)).andExpect(status().isOk());
        mvc.perform(delete("/api/admin/usuarios/" + usuario).header("Authorization",admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/admin/pedidos").header("Authorization",cozinheiro)).andExpect(status().isUnauthorized());
    }

    @Test
    void entregaProtegeEnderecoEPermiteRetiradaEConclusao() throws Exception {
        String admin = entrar("admin@email.com", "senha123");
        String endereco = """
            {"rua":"Praça de Teste","numero":"10","bairro":"Centro","cidade":"São Paulo","cep":"01001000","estado":"SP"}
            """;
        String cadastro = """
            {"nome":"Cliente entrega","email":"cliente-entrega@email.test","senha":"senha-segura","telefone":"11999999999","endereco":%s}
            """.formatted(endereco);
        String cliente = token(mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(cadastro))
            .andExpect(status().isCreated()));
        String novo = """
            {"endereco":%s,"pagamento":"ENTREGA","itens":[{"pratoId":1,"quantidade":1}]}
            """.formatted(endereco);
        var criado = mvc.perform(post("/api/pedidos").header("Authorization",cliente).contentType(MediaType.APPLICATION_JSON)
            .content(novo)).andExpect(status().isCreated()).andExpect(jsonPath("$.pagamento").value("ENTREGA")).andReturn();
        long id = json.readTree(criado.getResponse().getContentAsString()).get("numero").asLong();
        for (String etapa : java.util.List.of("EM_PREPARO", "PRONTO")) {
            mvc.perform(patch("/api/admin/pedidos/" + id + "/status").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + etapa + "\"}"))
                .andExpect(status().isOk());
        }
        String entregador = cadastrarEntregador(admin, "entrega-teste1@email.test");
        String outro = cadastrarEntregador(admin, "entrega-teste2@email.test");
        mvc.perform(get("/api/entregas").header("Authorization",cliente)).andExpect(status().isForbidden());
        mvc.perform(get("/api/entregas").header("Authorization",entregador))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].numero").value(id))
            .andExpect(jsonPath("$.content[0].endereco").doesNotExist());

        String rota = "/api/entregas/" + id;
        mvc.perform(post(rota + "/reservar").header("Authorization",entregador))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PRONTO"));
        mvc.perform(post(rota + "/reservar").header("Authorization",outro)).andExpect(status().isConflict());
        mvc.perform(get("/api/entregas").header("Authorization",outro))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].reservada").value(true))
            .andExpect(jsonPath("$.content[0].minha").value(false))
            .andExpect(jsonPath("$.content[0].endereco").doesNotExist());
        mvc.perform(post(rota + "/retirar").header("Authorization",entregador))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SAIU_ENTREGA"))
            .andExpect(jsonPath("$.endereco.cep").value("01001000"));
        mvc.perform(post(rota + "/retirar").header("Authorization",outro)).andExpect(status().isConflict());
        mvc.perform(post(rota + "/concluir").header("Authorization",outro)).andExpect(status().isNotFound());
        mvc.perform(post(rota + "/concluir").header("Authorization",entregador)).andExpect(status().isNoContent());
        mvc.perform(get("/api/entregas").param("historico","true").header("Authorization",entregador))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].numero").value(id))
            .andExpect(jsonPath("$.content[0].status").value("FINALIZADO"));
        mvc.perform(get("/api/entregas").param("historico","true").header("Authorization",outro))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty());
        mvc.perform(get("/api/pedidos/" + id + "/status").header("Authorization",cliente))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FINALIZADO"));
    }

    private String entrar(String email, String senha) throws Exception {
        return token(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(java.util.Map.of("email",email,"senha",senha)))).andExpect(status().isOk()));
    }

    private String cadastrarEntregador(String admin, String email) throws Exception {
        mvc.perform(post("/api/admin/usuarios").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON).content("""
            {"nome":"Entregador teste","email":"%s","senha":"senha-segura","perfil":"ENTREGADOR","ativo":true}
            """.formatted(email))).andExpect(status().isCreated());
        return entrar(email, "senha-segura");
    }

    private long id(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString()).get("id").asLong();
    }
}
