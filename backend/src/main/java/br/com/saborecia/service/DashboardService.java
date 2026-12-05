package br.com.saborecia.service;

import br.com.saborecia.dto.DashboardDto.*;
import br.com.saborecia.repository.DashboardRepository;
import java.time.*;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {
    public enum Periodo { HOJE, SEMANA, MES }
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private final DashboardRepository dados;

    public DashboardService(DashboardRepository dados) { this.dados = dados; }

    public Resumo resumo(Periodo periodo) {
        LocalDate fim = LocalDate.now(FUSO);
        return dados.resumo(inicio(fim,periodo).atStartOfDay(FUSO).toOffsetDateTime(),fim.plusDays(1).atStartOfDay(FUSO).toOffsetDateTime());
    }

    public List<Ranking> ranking(Periodo periodo) {
        LocalDate fim = LocalDate.now(FUSO);
        return dados.ranking(inicio(fim,periodo).atStartOfDay(FUSO).toOffsetDateTime(),fim.plusDays(1).atStartOfDay(FUSO).toOffsetDateTime());
    }

    public List<Venda> vendas(Periodo periodo) {
        LocalDate fim = LocalDate.now(FUSO);
        LocalDate inicio = inicio(fim,periodo);
        return dados.vendas(inicio,fim,inicio.atStartOfDay(FUSO).toOffsetDateTime(),fim.plusDays(1).atStartOfDay(FUSO).toOffsetDateTime());
    }

    private LocalDate inicio(LocalDate fim, Periodo periodo) {
        return switch (periodo) {
            case HOJE -> fim;
            case SEMANA -> fim.minusDays(6);
            case MES -> fim.minusDays(29);
        };
    }
}
