package br.com.saborecia.dto;

import java.math.BigDecimal;
import java.util.List;

public record CardapioDto(
    long id, String nome, String desc, String categoria, BigDecimal preco, String foto, int minutos,
    BigDecimal avaliacao, List<String> ingredientes
) {}
