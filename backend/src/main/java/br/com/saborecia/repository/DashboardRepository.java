package br.com.saborecia.repository;

import br.com.saborecia.dto.DashboardDto.*;
import java.time.*;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class DashboardRepository {
    private final JdbcClient jdbc;
    public DashboardRepository(JdbcClient jdbc) { this.jdbc = jdbc; }

    public Resumo resumo(OffsetDateTime inicio, OffsetDateTime fim) {
        return jdbc.sql("""
            with pedidos_periodo as (
                select id,valor_total from pedido where status<>'CANCELADO' and created_at>=? and created_at<?
            ), custos as (
                select f.prato_id,sum(fi.quantidade*fi.fator_correcao*i.custo_unitario)/f.rendimento custo
                from ficha_tecnica f join ficha_tecnica_item fi on fi.ficha_tecnica_id=f.id and fi.ativo
                join ingrediente i on i.id=fi.ingrediente_id
                group by f.prato_id,f.rendimento
            )
            select coalesce(sum(valor_total),0) faturamento,count(*) pedidos,coalesce(round(avg(valor_total),2),0) ticket,
                coalesce((select round(sum(pi.quantidade*c.custo)*100 / nullif(sum(pi.quantidade*pi.preco_unitario),0),2)
                    from pedido_item pi join pedidos_periodo p on p.id=pi.pedido_id join custos c on c.prato_id=pi.prato_id),0) food_cost
            from pedidos_periodo
            """).params(inicio,fim).query((rs,n) -> new Resumo(rs.getBigDecimal(1),rs.getLong(2),rs.getBigDecimal(3),rs.getBigDecimal(4))).single();
    }

    public List<Ranking> ranking(OffsetDateTime inicio, OffsetDateTime fim) {
        return jdbc.sql("""
            select pr.nome,sum(i.quantidade) quantidade from pedido_item i
            join prato pr on pr.id=i.prato_id join pedido p on p.id=i.pedido_id
            where p.status<>'CANCELADO' and p.created_at>=? and p.created_at<?
            group by pr.id,pr.nome order by quantidade desc,pr.nome limit 5
            """).params(inicio,fim).query((rs,n) -> new Ranking(rs.getString(1),rs.getLong(2))).list();
    }

    public List<Venda> vendas(LocalDate inicio, LocalDate fim, OffsetDateTime corteInicio, OffsetDateTime corteFim) {
        return jdbc.sql("""
            select dias.dia::date,coalesce(sum(p.valor_total),0),count(p.id)
            from generate_series(cast(? as date)::timestamp,cast(? as date)::timestamp,interval '1 day') dias(dia)
            left join pedido p on cast(p.created_at at time zone 'America/Sao_Paulo' as date)=dias.dia
                and p.status<>'CANCELADO' and p.created_at>=? and p.created_at<?
            group by dias.dia order by dias.dia
            """).params(inicio,fim,corteInicio,corteFim).query((rs,n) ->
                new Venda(rs.getObject(1,LocalDate.class),rs.getBigDecimal(2),rs.getLong(3))).list();
    }
}
