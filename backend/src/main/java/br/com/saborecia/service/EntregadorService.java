package br.com.saborecia.service;

import br.com.saborecia.dto.EntregadorDto.*;
import br.com.saborecia.repository.EntregadorRepository;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EntregadorService {
    private final EntregadorRepository dados;
    public EntregadorService(EntregadorRepository dados) { this.dados = dados; }

    public Page<Entregador> listar(Pageable page) { return dados.listar(page); }
    public Entregador criar(Novo input) { return dados.criar(input); }
    public void mudar(long id, Status status) {
        if (dados.mudar(id,status) == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Entregador não encontrado");
    }
}
