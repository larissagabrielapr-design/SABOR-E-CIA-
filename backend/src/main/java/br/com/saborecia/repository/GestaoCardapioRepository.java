package br.com.saborecia.repository;

import br.com.saborecia.dto.GestaoCardapioDto.*;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class GestaoCardapioRepository {
    private final JdbcClient jdbc;
    private final RowMapper<Categoria> categoria = (rs,n) -> new Categoria(rs.getLong("id"), rs.getString("nome"),
        rs.getString("descricao"), rs.getInt("ordem"), rs.getString("status"));
    private final RowMapper<Prato> prato = (rs,n) -> new Prato(rs.getLong("id"), rs.getLong("categoria_id"),
        rs.getString("categoria"), rs.getString("nome"), rs.getString("descricao"), rs.getString("foto_url"),
        rs.getBigDecimal("preco_venda"), rs.getInt("tempo_preparo_min"), Status.valueOf(rs.getString("status")), rs.getBoolean("destaque"));
    private static final String PRATOS = "select p.*, c.nome categoria from prato p join categoria c on c.id=p.categoria_id";

    public GestaoCardapioRepository(JdbcClient jdbc) { this.jdbc = jdbc; }

    public Page<Categoria> categorias(Pageable page) {
        var dados = jdbc.sql("select * from categoria order by ordem,id limit ? offset ?")
            .params(page.getPageSize(), page.getOffset()).query(categoria).list();
        return new PageImpl<>(dados, page, jdbc.sql("select count(*) from categoria").query(Long.class).single());
    }

    public Optional<Categoria> categoria(long id) {
        return jdbc.sql("select * from categoria where id=?").param(id).query(categoria).optional();
    }

    public long criarCategoria(CategoriaInput input) {
        return jdbc.sql("insert into categoria(nome,descricao,ordem) values(?,?,?) returning id")
            .params(input.nome().strip(), input.descricao(), input.ordem()).query(Long.class).single();
    }

    public void editarCategoria(long id, CategoriaInput input) {
        jdbc.sql("update categoria set nome=?, descricao=?, ordem=? where id=?")
            .params(input.nome().strip(), input.descricao(), input.ordem(), id).update();
    }

    public void desativarCategoria(long id) {
        jdbc.sql("update categoria set status='INATIVO' where id=?").param(id).update();
    }

    public Page<Prato> pratos(Long categoriaId, Pageable page) {
        String filtro = categoriaId == null ? "" : " where p.categoria_id=:categoria ";
        var listagem = jdbc.sql(PRATOS + filtro + " order by p.id limit :limite offset :inicio");
        var contagem = jdbc.sql("select count(*) from prato p" + filtro);
        if (categoriaId != null) {
            listagem.param("categoria", categoriaId);
            contagem.param("categoria", categoriaId);
        }
        var dados = listagem.param("limite", page.getPageSize()).param("inicio", page.getOffset()).query(prato).list();
        return new PageImpl<>(dados, page, contagem.query(Long.class).single());
    }

    public Optional<Prato> prato(long id, boolean lock) {
        return jdbc.sql(PRATOS + " where p.id=?" + (lock ? " for update of p" : ""))
            .param(id).query(prato).optional();
    }

    public long criarPrato(PratoInput input) {
        return jdbc.sql("""
            insert into prato(categoria_id,nome,descricao,foto_url,preco_venda,tempo_preparo_min,status,destaque)
            values(?,?,?,?,?,?,?,?) returning id
            """).params(input.categoriaId(), input.nome().strip(), input.descricao(), input.foto(), input.preco(),
                input.minutos(), input.status().name(), input.destaque()).query(Long.class).single();
    }

    public void editarPrato(long id, PratoInput input) {
        jdbc.sql("""
            update prato set categoria_id=?,nome=?,descricao=?,foto_url=?,preco_venda=?,tempo_preparo_min=?,status=?,destaque=?
            where id=?
            """).params(input.categoriaId(), input.nome().strip(), input.descricao(), input.foto(), input.preco(),
                input.minutos(), input.status().name(), input.destaque(), id).update();
    }

    public void desativarPrato(long id) {
        jdbc.sql("update prato set status='INATIVO' where id=?").param(id).update();
    }

    public Optional<Ficha> ficha(long id) {
        return jdbc.sql("select id,rendimento,modo_preparo from ficha_tecnica where prato_id=?").param(id)
            .query((rs,n) -> new Ficha(rs.getInt("rendimento"), rs.getString("modo_preparo"), jdbc.sql("""
                select f.*, i.nome, i.custo_unitario from ficha_tecnica_item f join ingrediente i on i.id=f.ingrediente_id
                where f.ficha_tecnica_id=? and f.ativo order by f.id
                """).param(rs.getLong("id")).query((linha,k) -> new LinhaFicha(linha.getLong("ingrediente_id"),
                    linha.getString("nome"), linha.getString("unidade"), linha.getBigDecimal("quantidade"),
                    linha.getBigDecimal("fator_correcao"), linha.getBigDecimal("custo_unitario"))).list())).optional();
    }

    public void salvarFicha(long id, FichaInput input) {
        long ficha = jdbc.sql("""
            insert into ficha_tecnica(prato_id,rendimento,modo_preparo) values(?,?,?)
            on conflict (prato_id) do update set rendimento=excluded.rendimento, modo_preparo=excluded.modo_preparo
            returning id
            """).params(id, input.rendimento(), input.modoPreparo()).query(Long.class).single();
        jdbc.sql("update ficha_tecnica_item set ativo=false where ficha_tecnica_id=?").param(ficha).update();
        for (ItemFicha item : input.itens()) {
            jdbc.sql("""
                insert into ficha_tecnica_item(ficha_tecnica_id,ingrediente_id,quantidade,unidade,fator_correcao)
                select ?,id,?,unidade_padrao,? from ingrediente where id=?
                on conflict (ficha_tecnica_id,ingrediente_id) do update set quantidade=excluded.quantidade,
                    unidade=excluded.unidade,fator_correcao=excluded.fator_correcao,ativo=true
                """).params(ficha, item.quantidade(), item.fatorCorrecao(), item.ingredienteId()).update();
        }
    }
}
