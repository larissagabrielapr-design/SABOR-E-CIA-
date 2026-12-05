package br.com.saborecia.repository;

import br.com.saborecia.dto.EntregadorDto.*;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class EntregadorRepository {
    private final JdbcClient jdbc;
    private final RowMapper<Entregador> mapper = (rs,n) -> new Entregador(rs.getLong("id"),rs.getString("nome"),
        rs.getString("telefone"),rs.getString("veiculo"),Status.valueOf(rs.getString("status")));

    public EntregadorRepository(JdbcClient jdbc) { this.jdbc = jdbc; }

    public Page<Entregador> listar(Pageable page) {
        var dados = jdbc.sql("select * from entregador where status<>'INATIVO' order by nome,id limit ? offset ?")
            .params(page.getPageSize(),page.getOffset()).query(mapper).list();
        long total = jdbc.sql("select count(*) from entregador where status<>'INATIVO'").query(Long.class).single();
        return new PageImpl<>(dados,page,total);
    }

    public Entregador criar(Novo input) {
        return jdbc.sql("insert into entregador(nome,telefone,veiculo) values(?,?,?) returning *")
            .params(input.nome(),input.telefone(),input.veiculo()).query(mapper).single();
    }

    public int mudar(long id, Status status) {
        return jdbc.sql("update entregador set status=? where id=? and status<>'INATIVO'")
            .params(status.name(),id).update();
    }
}
