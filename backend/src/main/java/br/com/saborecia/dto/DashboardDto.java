package br.com.saborecia.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class DashboardDto {
    private DashboardDto() {}
    public record Resumo(BigDecimal faturamento, long totalPedidos, BigDecimal ticketMedio, BigDecimal foodCostMedio) {}
    public record Ranking(String nome, long quantidade) {}
    public record Venda(LocalDate data, BigDecimal total, long pedidos) {}
}
