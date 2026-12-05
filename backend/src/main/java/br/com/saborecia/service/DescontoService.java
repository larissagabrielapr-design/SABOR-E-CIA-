package br.com.saborecia.service;

import br.com.saborecia.dto.DescontoDto.*;
import br.com.saborecia.repository.DescontoRepository;
import java.util.Locale;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DescontoService {
    private final DescontoRepository dados;
    public DescontoService(DescontoRepository dados) { this.dados = dados; }

    public Page<Cupom> cupons(Pageable page) { return dados.cupons(page); }
    public Page<Promocao> promocoes(Pageable page) { return dados.promocoes(page); }
    public Cupom criarCupom(CupomInput input) { return dados.criarCupom(codigo(input.codigo()),input); }
    public Promocao criarPromocao(PromocaoInput input) { return dados.criarPromocao(input); }
    public void ativarCupom(long id, boolean ativo) { verificar(dados.ativarCupom(id,ativo)); }
    public void ativarPromocao(long id, boolean ativa) { verificar(dados.ativarPromocao(id,ativa)); }
    public void removerCupom(long id) { verificar(dados.removerCupom(id)); }
    public void removerPromocao(long id) { verificar(dados.removerPromocao(id)); }

    public int consultar(String value) { return dados.consultar(codigo(value)).orElseThrow(DescontoService::invalido); }
    public int consumir(String value) {
        return value == null || value.isBlank() ? 0 : dados.consumir(codigo(value)).orElseThrow(DescontoService::invalido);
    }

    private static String codigo(String value) { return value.strip().toUpperCase(Locale.ROOT); }
    private static void verificar(int linhas) {
        if (linhas == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Registro não encontrado");
    }
    private static ResponseStatusException invalido() {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"Cupom inválido ou esgotado");
    }
}
