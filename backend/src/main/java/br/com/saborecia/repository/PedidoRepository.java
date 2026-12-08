package br.com.saborecia.repository;

import br.com.saborecia.dto.PedidoDto.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PedidoRepository {
    public record Cabecalho(long id, long clienteId, String cliente, Instant data, Status status, BigDecimal total,
        Pagamento pagamento, String endereco, String canal, String motivo, Long entregadorId) {}
    public record Necessidade(long ingredienteId, String nome, BigDecimal quantidade) {}

    private final JdbcClient jdbc;
    public PedidoRepository(JdbcClient jdbc) { this.jdbc = jdbc; }

    public long criar(long cliente, Novo input, BigDecimal total, String endereco) {
        return jdbc.sql("""
            insert into pedido(cliente_id,status,valor_total,endereco_entrega,pagamento)
            values(?, 'RECEBIDO', ?, ?, ?) returning id
            """).params(cliente, total, endereco, input.pagamento().name()).query(Long.class).single();
    }

    public void adicionar(long id, Linha linha, BigDecimal preco) {
        jdbc.sql("insert into pedido_item(pedido_id,prato_id,quantidade,preco_unitario,observacoes) values(?,?,?,?,?)")
            .params(id, linha.pratoId(), linha.quantidade(), preco, linha.observacoes()).update();
    }

    public Cabecalho buscar(long id, boolean lock) {
        return jdbc.sql("""
            select p.*, u.nome cliente from pedido p join usuario u on u.id = p.cliente_id where p.id = ?
            """ + (lock ? " for update of p" : "")).param(id).query((rs, n) ->
                new Cabecalho(rs.getLong("id"), rs.getLong("cliente_id"), rs.getString("cliente"),
                    rs.getObject("created_at", OffsetDateTime.class).toInstant(), Status.valueOf(rs.getString("status")),
                    rs.getBigDecimal("valor_total"), Pagamento.valueOf(rs.getString("pagamento")),
                    rs.getString("endereco_entrega"), rs.getString("canal"), rs.getString("motivo_cancelamento"),
                    rs.getObject("entregador_id", Long.class)))
            .optional().orElse(null);
    }

    public List<Long> ids(Map<String, ?> filtro, int limite, long offset) {
        return jdbc.sql("select id from pedido where " + filtros(filtro) + " order by created_at desc,id desc limit :limite offset :offset")
            .params(filtro).param("limite", limite).param("offset", offset).query(Long.class).list();
    }

    public long total(Map<String, ?> filtro) {
        return jdbc.sql("select count(*) from pedido where " + filtros(filtro)).params(filtro).query(Long.class).single();
    }

    private String filtros(Map<String, ?> filtro) {
        StringBuilder where = new StringBuilder("true");
        if (filtro.containsKey("cliente")) where.append(" and cliente_id = :cliente");
        if (filtro.containsKey("status")) where.append(" and status = :status");
        if (filtro.containsKey("canal")) where.append(" and canal = :canal");
        if (filtro.containsKey("inicio")) where.append(" and created_at >= :inicio and created_at < :fim");
        return where.toString();
    }

    private static final String FILA_ENTREGA = """
        from pedido where (not :historico and status in ('PRONTO','SAIU_ENTREGA'))
            or (:historico and status = 'FINALIZADO' and entregador_id = :usuario)
        """;

    public List<Long> idsEntrega(long usuario, boolean historico, int limite, long inicio) {
        return jdbc.sql("select id " + FILA_ENTREGA
            + " order by case when :historico then updated_at end desc, case when entregador_id = :usuario then 0 else 1 end, created_at, id limit :limite offset :inicio")
            .param("usuario", usuario).param("historico", historico).param("limite", limite).param("inicio", inicio).query(Long.class).list();
    }

    public long totalEntrega(long usuario, boolean historico) {
        return jdbc.sql("select count(*) " + FILA_ENTREGA).param("usuario", usuario).param("historico", historico).query(Long.class).single();
    }

    public void atribuirEntregador(long id, long usuario) {
        jdbc.sql("update pedido set entregador_id=?, updated_at=now() where id=?").params(usuario, id).update();
    }

    public List<Item> itens(long id) {
        return jdbc.sql("""
            select i.prato_id, p.nome, i.quantidade, i.preco_unitario, i.observacoes
            from pedido_item i join prato p on p.id = i.prato_id where i.pedido_id = ? order by i.id
            """).param(id).query((rs, n) -> new Item(rs.getLong(1), rs.getString(2), rs.getInt(3),
                rs.getBigDecimal(4), rs.getString(5))).list();
    }

    public List<Evento> timeline(long id) {
        return jdbc.sql("select status, created_at from pedido_status_historico where pedido_id = ? order by id")
            .param(id).query((rs, n) -> new Evento(Status.valueOf(rs.getString(1)),
                rs.getObject(2, OffsetDateTime.class).toInstant())).list();
    }

    public List<Necessidade> ficha(long pratoId, int porcoes) {
        return jdbc.sql("""
            select i.id, i.nome, greatest(round(fi.quantidade * fi.fator_correcao * ? / f.rendimento, 4),0.0001)
            from ficha_tecnica_item fi join ficha_tecnica f on f.id = fi.ficha_tecnica_id
            join ingrediente i on i.id = fi.ingrediente_id where f.prato_id = ? and fi.ativo
            """).params(porcoes, pratoId).query((rs, n) ->
                new Necessidade(rs.getLong(1), rs.getString(2), rs.getBigDecimal(3))).list();
    }

    public void bloquearIngrediente(long ingrediente) {
        jdbc.sql("select id from ingrediente where id = ? for update").param(ingrediente).query(Long.class).single();
    }

    public boolean ingredienteAtivo(long ingrediente) {
        return jdbc.sql("select status='ATIVO' from ingrediente where id=?").param(ingrediente).query(Boolean.class).single();
    }

    public BigDecimal saldo(long ingrediente) {
        return jdbc.sql("""
            select coalesce(sum(case when tipo='SAIDA' then -quantidade else quantidade end),0)
            from estoque_movimentacao where ingrediente_id = ?
            """).param(ingrediente).query(BigDecimal.class).single();
    }

    public void saida(long id, long usuario, Necessidade necessidade) {
        jdbc.sql("""
            insert into estoque_movimentacao(ingrediente_id,tipo,quantidade,motivo,pedido_id,usuario_id)
            values(?, 'SAIDA', ?, 'VENDA', ?, ?)
            """).params(necessidade.ingredienteId(), necessidade.quantidade(), id, usuario).update();
    }

    public void estornar(long id, long usuario) {
        jdbc.sql("""
            insert into estoque_movimentacao(ingrediente_id,tipo,quantidade,motivo,pedido_id,usuario_id)
            select ingrediente_id,'ESTORNO',quantidade,'ESTORNO',pedido_id,?
            from estoque_movimentacao where pedido_id=? and tipo='SAIDA' and motivo='VENDA'
            """).params(usuario, id).update();
    }

    public void mudar(long id, Status status, String motivo) {
        jdbc.sql("update pedido set status=?, motivo_cancelamento=?, updated_at=now() where id=?")
            .params(status.name(), motivo, id).update();
    }

    public void evento(long id, long usuario, Status status) {
        jdbc.sql("insert into pedido_status_historico(pedido_id,usuario_id,status) values(?,?,?)")
            .params(id, usuario, status.name()).update();
    }
}
