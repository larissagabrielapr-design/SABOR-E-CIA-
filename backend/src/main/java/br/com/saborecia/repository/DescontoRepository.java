package br.com.saborecia.repository;

import br.com.saborecia.dto.DescontoDto.*;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class DescontoRepository {
    private final JdbcClient jdbc;
    private final RowMapper<Cupom> cupom = (rs,n) -> new Cupom(rs.getLong("id"),rs.getString("codigo"),
        rs.getInt("desconto"),rs.getInt("usos"),rs.getBoolean("ativo"));
    private final RowMapper<Promocao> promocao = (rs,n) -> new Promocao(rs.getLong("id"),rs.getString("nome"),
        rs.getInt("desconto"),rs.getObject("validade",LocalDate.class),rs.getBoolean("ativa"));

    public DescontoRepository(JdbcClient jdbc) { this.jdbc = jdbc; }

    public Page<Cupom> cupons(Pageable page) {
        var dados = jdbc.sql("select * from cupom where not removido order by id desc limit ? offset ?")
            .params(page.getPageSize(),page.getOffset()).query(cupom).list();
        return new PageImpl<>(dados,page,jdbc.sql("select count(*) from cupom where not removido").query(Long.class).single());
    }

    public Page<Promocao> promocoes(Pageable page) {
        var dados = jdbc.sql("select * from promocao where not removida order by id desc limit ? offset ?")
            .params(page.getPageSize(),page.getOffset()).query(promocao).list();
        return new PageImpl<>(dados,page,jdbc.sql("select count(*) from promocao where not removida").query(Long.class).single());
    }

    public Cupom criarCupom(String codigo, CupomInput input) {
        return jdbc.sql("insert into cupom(codigo,desconto,usos,ativo) values(?,?,?,?) returning *")
            .params(codigo,input.desconto(),input.usos(),input.ativo()).query(cupom).single();
    }

    public Promocao criarPromocao(PromocaoInput input) {
        return jdbc.sql("insert into promocao(nome,desconto,validade,ativa) values(?,?,?,?) returning *")
            .params(input.nome(),input.desconto(),input.validade(),input.ativa()).query(promocao).single();
    }

    public int ativarCupom(long id, boolean ativo) {
        return jdbc.sql("update cupom set ativo=? where id=? and not removido").params(ativo,id).update();
    }

    public int ativarPromocao(long id, boolean ativa) {
        return jdbc.sql("update promocao set ativa=? where id=? and not removida").params(ativa,id).update();
    }

    public int removerCupom(long id) {
        return jdbc.sql("update cupom set removido=true,ativo=false where id=? and not removido").param(id).update();
    }

    public int removerPromocao(long id) {
        return jdbc.sql("update promocao set removida=true,ativa=false where id=? and not removida").param(id).update();
    }

    public Optional<Integer> consultar(String codigo) {
        return jdbc.sql("select desconto from cupom where codigo=? and ativo and not removido and usos>0")
            .param(codigo).query(Integer.class).optional();
    }

    public Optional<Integer> consumir(String codigo) {
        return jdbc.sql("update cupom set usos=usos-1 where codigo=? and ativo and not removido and usos>0 returning desconto")
            .param(codigo).query(Integer.class).optional();
    }
}
