package br.com.saborecia.repository;

import br.com.saborecia.dto.ComprasDto.*;
import br.com.saborecia.dto.EstoqueDto.Unidade;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ComprasRepository {
    private static final String OFERTAS = """
        select o.*, f.razao_social fornecedor, i.nome ingrediente,
        case
          when o.unidade_venda in ('KG','L') and i.unidade_padrao in ('G','ML') then o.preco/1000
          when o.unidade_venda in ('G','ML') and i.unidade_padrao in ('KG','L') then o.preco*1000
          else o.preco end preco_padrao
        from fornecedor_produto o join fornecedor f on f.id=o.fornecedor_id
        join ingrediente i on i.id=o.ingrediente_id
        """;
    private static final String COMPRAS = """
        select p.*, f.razao_social fornecedor from pedido_compra p join fornecedor f on f.id=p.fornecedor_id
        """;
    private final JdbcClient jdbc;
    private final RowMapper<Fornecedor> fornecedor = (rs,n) -> new Fornecedor(rs.getLong("id"),
        rs.getString("razao_social"), rs.getString("cnpj"), rs.getString("telefone"), rs.getString("email"),
        rs.getString("categorias"), rs.getString("status"));
    private final RowMapper<Oferta> oferta = (rs,n) -> new Oferta(rs.getLong("id"),rs.getLong("fornecedor_id"),
        rs.getString("fornecedor"),rs.getLong("ingrediente_id"),rs.getString("ingrediente"),rs.getBigDecimal("preco"),
        Unidade.valueOf(rs.getString("unidade_venda")),rs.getBigDecimal("preco_padrao"),rs.getString("status"));
    private final RowMapper<Item> item = (rs,n) -> new Item(rs.getLong("id"),rs.getLong("ingrediente_id"),
        rs.getString("nome"),rs.getBigDecimal("quantidade"),rs.getBigDecimal("preco_unitario"),rs.getBigDecimal("subtotal"));
    private final RowMapper<Compra> compra = (rs,n) -> new Compra(rs.getLong("id"), rs.getLong("fornecedor_id"),
        rs.getString("fornecedor"), StatusCompra.valueOf(rs.getString("status")), rs.getBigDecimal("valor_total"),
        rs.getObject("created_at",OffsetDateTime.class).toInstant(), itens(rs.getLong("id")));

    public ComprasRepository(JdbcClient jdbc) { this.jdbc = jdbc; }

    public Page<Fornecedor> fornecedores(Pageable page) {
        var dados = jdbc.sql("select * from fornecedor order by razao_social,id limit ? offset ?")
            .params(page.getPageSize(),page.getOffset()).query(fornecedor).list();
        return new PageImpl<>(dados,page,jdbc.sql("select count(*) from fornecedor").query(Long.class).single());
    }

    public Optional<Fornecedor> fornecedor(long id) {
        return jdbc.sql("select * from fornecedor where id=?").param(id).query(fornecedor).optional();
    }

    public long criarFornecedor(FornecedorInput input, String cnpj) {
        return jdbc.sql("""
            insert into fornecedor(razao_social,cnpj,telefone,email,categorias) values(?,?,?,?,?) returning id
            """).params(input.razaoSocial(),cnpj,input.telefone(),input.email(),input.categorias()).query(Long.class).single();
    }

    public void editarFornecedor(long id, FornecedorInput input, String cnpj) {
        jdbc.sql("update fornecedor set razao_social=?,cnpj=?,telefone=?,email=?,categorias=? where id=?")
            .params(input.razaoSocial(),cnpj,input.telefone(),input.email(),input.categorias(),id).update();
    }

    public void desativarFornecedor(long id) {
        jdbc.sql("update fornecedor set status='INATIVO' where id=?").param(id).update();
    }

    public Oferta salvarOferta(long fornecedor, OfertaInput input) {
        long id = jdbc.sql("""
            insert into fornecedor_produto(fornecedor_id,ingrediente_id,preco,unidade_venda)
            values(?,?,?,?) on conflict (fornecedor_id,ingrediente_id)
            do update set preco=excluded.preco,unidade_venda=excluded.unidade_venda,status='ATIVO' returning id
            """).params(fornecedor,input.ingredienteId(),input.preco(),input.unidade().name()).query(Long.class).single();
        jdbc.sql("insert into fornecedor_preco_historico(fornecedor_produto_id,preco,unidade_venda) values(?,?,?)")
            .params(id,input.preco(),input.unidade().name()).update();
        return jdbc.sql(OFERTAS + " where o.id=?").param(id).query(oferta).single();
    }

    public Optional<Oferta> oferta(long fornecedor, long ingrediente) {
        return jdbc.sql(OFERTAS + " where o.fornecedor_id=? and o.ingrediente_id=? and o.status='ATIVO' and i.status='ATIVO'")
            .params(fornecedor,ingrediente).query(oferta).optional();
    }

    public void desativarOferta(long fornecedor, long ingrediente) {
        jdbc.sql("update fornecedor_produto set status='INATIVO' where fornecedor_id=? and ingrediente_id=?")
            .params(fornecedor,ingrediente).update();
    }

    public Page<Oferta> ofertas(long id, boolean cotacao, Pageable page) {
        String filtro = cotacao
            ? " where o.ingrediente_id=:id and o.status='ATIVO' and f.status='ATIVO' and i.status='ATIVO'"
            : " where o.fornecedor_id=:id";
        var dados = jdbc.sql(OFERTAS + filtro + " order by preco_padrao,o.id limit :limite offset :inicio")
            .param("id",id).param("limite",page.getPageSize()).param("inicio",page.getOffset()).query(oferta).list();
        long total = jdbc.sql("select count(*) from (" + OFERTAS + filtro + ") ofertas")
            .param("id",id).query(Long.class).single();
        return new PageImpl<>(dados,page,total);
    }

    public Page<Historico> historico(long fornecedor, long ingrediente, Pageable page) {
        String filtro = """
            from fornecedor_preco_historico h join fornecedor_produto o on o.id=h.fornecedor_produto_id
            where o.fornecedor_id=:f and o.ingrediente_id=:i
            """;
        var dados = jdbc.sql("select h.* " + filtro + " order by h.id desc limit :limite offset :inicio")
            .param("f",fornecedor).param("i",ingrediente).param("limite",page.getPageSize()).param("inicio",page.getOffset())
            .query((rs,n) -> new Historico(rs.getBigDecimal("preco"), Unidade.valueOf(rs.getString("unidade_venda")),
                rs.getObject("created_at",OffsetDateTime.class).toInstant())).list();
        long total = jdbc.sql("select count(*) " + filtro).param("f",fornecedor).param("i",ingrediente).query(Long.class).single();
        return new PageImpl<>(dados,page,total);
    }

    public Page<Compra> compras(Pageable page) {
        var dados = jdbc.sql(COMPRAS + " order by p.id desc limit ? offset ?")
            .params(page.getPageSize(),page.getOffset()).query(compra).list();
        return new PageImpl<>(dados,page,jdbc.sql("select count(*) from pedido_compra").query(Long.class).single());
    }

    public Optional<Compra> compra(long id, boolean lock) {
        return jdbc.sql(COMPRAS + " where p.id=?" + (lock ? " for update of p" : ""))
            .param(id).query(compra).optional();
    }

    public long novo(long fornecedor, long usuario, BigDecimal total) {
        return jdbc.sql("""
            insert into pedido_compra(fornecedor_id,usuario_id,status,valor_total) values(?,?,'RASCUNHO',?) returning id
            """).params(fornecedor,usuario,total).query(Long.class).single();
    }

    public void editar(long id, long fornecedor, BigDecimal total) {
        jdbc.sql("update pedido_compra set fornecedor_id=?, valor_total=? where id=?").params(fornecedor,total,id).update();
        jdbc.sql("update pedido_compra_item set ativo=false where pedido_compra_id=?").param(id).update();
    }

    public void item(long id, Item item) {
        jdbc.sql("""
            insert into pedido_compra_item(pedido_compra_id,ingrediente_id,quantidade,preco_unitario,subtotal)
            values(?,?,?,?,?)
            """).params(id,item.ingredienteId(),item.quantidade(),item.preco(),item.subtotal()).update();
    }

    public void mudar(long id, StatusCompra status) {
        jdbc.sql("update pedido_compra set status=? where id=?").params(status.name(),id).update();
    }

    public void receber(long compra, long usuario, Item item, Lote lote) {
        jdbc.sql("""
            insert into estoque_movimentacao(ingrediente_id,tipo,quantidade,motivo,lote,validade,custo_unitario,pedido_compra_id,usuario_id)
            values(?,'ENTRADA',?,'COMPRA',?,?,?,?,?)
            """).params(item.ingredienteId(),item.quantidade(),lote.lote(),lote.validade(),item.preco(),compra,usuario).update();
        jdbc.sql("update ingrediente set custo_unitario=? where id=?").params(item.preco(),item.ingredienteId()).update();
    }

    private List<Item> itens(long id) {
        return jdbc.sql("""
            select pc.*, i.nome from pedido_compra_item pc join ingrediente i on i.id=pc.ingrediente_id
            where pc.pedido_compra_id=? and pc.ativo order by pc.id
            """).param(id).query(item).list();
    }
}
