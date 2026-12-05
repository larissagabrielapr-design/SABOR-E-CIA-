package br.com.saborecia.repository;

import br.com.saborecia.dto.EstoqueDto.*;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class EstoqueRepository {
    private static final String SALDOS = """
        select i.*, coalesce((select sum(case when m.tipo='SAIDA' then -m.quantidade else m.quantidade end)
            from estoque_movimentacao m where m.ingrediente_id=i.id),0) saldo
        from ingrediente i
        """;
    private final JdbcClient jdbc;
    private final RowMapper<Ingrediente> ingrediente = (rs, n) -> new Ingrediente(rs.getLong("id"),
        rs.getString("nome"), rs.getString("sku"), Unidade.valueOf(rs.getString("unidade_padrao")),
        rs.getBigDecimal("estoque_minimo"), rs.getBigDecimal("custo_unitario"), rs.getString("status"),
        rs.getBigDecimal("saldo"));

    public EstoqueRepository(JdbcClient jdbc) { this.jdbc = jdbc; }

    public Page<Ingrediente> listar(String q, boolean alertas, Pageable page) {
        String tabela = " from (" + SALDOS + ") s where lower(s.nome) like lower(:q) "
            + (alertas ? "and s.status='ATIVO' and s.saldo<s.estoque_minimo " : "");
        String busca = "%" + q + "%";
        var dados = jdbc.sql("select s.*" + tabela + "order by nome,id limit :limite offset :inicio")
            .param("q", busca).param("limite", page.getPageSize()).param("inicio", page.getOffset()).query(ingrediente).list();
        long total = jdbc.sql("select count(*)" + tabela).param("q", busca).query(Long.class).single();
        return new PageImpl<>(dados, page, total);
    }

    public Optional<Ingrediente> buscar(long id) {
        return jdbc.sql(SALDOS + " where i.id = ?").param(id).query(ingrediente).optional();
    }

    public long criar(Entrada input) {
        return jdbc.sql("""
            insert into ingrediente(nome,sku,unidade_padrao,estoque_minimo,custo_unitario)
            values(?,?,?,?,?) returning id
            """).params(input.nome().strip(), input.sku().strip(), input.unidade().name(), input.minimo(), input.custo())
            .query(Long.class).single();
    }

    public void editar(long id, Entrada input) {
        jdbc.sql("update ingrediente set nome=?, sku=?, estoque_minimo=?, custo_unitario=? where id=?")
            .params(input.nome().strip(), input.sku().strip(), input.minimo(), input.custo(), id).update();
    }

    public void desativar(long id) {
        jdbc.sql("update ingrediente set status='INATIVO' where id=?").param(id).update();
    }

    public void movimento(Movimentar input, long usuario) {
        jdbc.sql("""
            insert into estoque_movimentacao(ingrediente_id,tipo,quantidade,motivo,lote,validade,custo_unitario,usuario_id)
            values(?,?,?,?,?,?,?,?)
            """).params(input.ingredienteId(), input.tipo().name(), input.quantidade(), input.motivo().name(),
                input.lote(), input.validade(), input.custo(), usuario).update();
    }

    public Page<Movimento> movimentos(Long id, Pageable page) {
        String filtro = id == null ? "" : " where m.ingrediente_id=:id ";
        String joins = """
            from estoque_movimentacao m join ingrediente i on i.id=m.ingrediente_id
            left join usuario u on u.id=m.usuario_id
            """;
        var lista = jdbc.sql("select m.*, i.nome ingrediente, u.nome usuario " + joins + filtro + " order by m.id desc limit :limite offset :inicio");
        var contagem = jdbc.sql("select count(*) from estoque_movimentacao m" + filtro);
        if (id != null) {
            lista.param("id", id);
            contagem.param("id", id);
        }
        var dados = lista.param("limite", page.getPageSize()).param("inicio", page.getOffset())
            .query((rs, n) -> new Movimento(rs.getLong("id"), rs.getLong("ingrediente_id"), rs.getString("ingrediente"),
                rs.getString("tipo"), rs.getString("motivo"), rs.getBigDecimal("quantidade"), rs.getString("lote"),
                rs.getObject("validade", LocalDate.class), rs.getBigDecimal("custo_unitario"),
                rs.getObject("pedido_id", Long.class), rs.getObject("pedido_compra_id", Long.class),
                rs.getString("usuario"), rs.getObject("created_at", OffsetDateTime.class).toInstant())).list();
        return new PageImpl<>(dados, page, contagem.query(Long.class).single());
    }
}
