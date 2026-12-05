package br.com.saborecia.repository;

import br.com.saborecia.model.Prato;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface CardapioRepository extends JpaRepository<Prato, Long> {
    String BASE = """
        from prato p join categoria c on c.id = p.categoria_id
        where p.status = 'ATIVO' and c.status = 'ATIVO'
        and exists (select 1 from ficha_tecnica f join ficha_tecnica_item fi on fi.ficha_tecnica_id = f.id
                    where f.prato_id = p.id and fi.ativo)
        and not exists (select 1 from ficha_tecnica f join ficha_tecnica_item fi on fi.ficha_tecnica_id=f.id
                        join ingrediente i on i.id=fi.ingrediente_id where f.prato_id=p.id and fi.ativo and i.status<>'ATIVO')
        """;
    String COLUMNS = """
        select p.id, p.nome, p.descricao, c.nome as categoria, p.preco_venda as preco,
               p.foto_url as foto, p.tempo_preparo_min as minutos, p.avaliacao
        """;

    interface Item {
        Long getId();
        String getNome();
        String getDescricao();
        String getCategoria();
        BigDecimal getPreco();
        String getFoto();
        int getMinutos();
        BigDecimal getAvaliacao();
    }

    @Query(value = COLUMNS + BASE + " and (:categoria = '' or c.nome = :categoria) order by c.ordem, p.id",
        countQuery = "select count(*) " + BASE + " and (:categoria = '' or c.nome = :categoria)", nativeQuery = true)
    Page<Item> listar(String categoria, Pageable page);

    @Query(value = COLUMNS + BASE + " and p.id = :id", nativeQuery = true)
    Optional<Item> detalhe(long id);

    @Query(value = """
        select i.nome from ficha_tecnica f
        join ficha_tecnica_item fi on fi.ficha_tecnica_id = f.id
        join ingrediente i on i.id = fi.ingrediente_id
        where f.prato_id = :id and fi.ativo order by fi.id
        """, nativeQuery = true)
    List<String> ingredientes(long id);
}
