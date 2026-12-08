package br.com.saborecia.service;

import br.com.saborecia.dto.AuthDto.Endereco;
import br.com.saborecia.dto.PedidoDto.*;
import br.com.saborecia.repository.PedidoRepository;
import br.com.saborecia.repository.PedidoRepository.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PedidoService {
    private static final List<Status> FLUXO = List.of(Status.RECEBIDO, Status.CONFIRMADO, Status.EM_PREPARO,
        Status.PRONTO, Status.SAIU_ENTREGA, Status.FINALIZADO);
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private final PedidoRepository pedidos;
    private final CardapioService cardapio;
    private final ObjectMapper json;
    private final DescontoService descontos;

    public PedidoService(PedidoRepository pedidos, CardapioService cardapio, ObjectMapper json, DescontoService descontos) {
        this.pedidos = pedidos;
        this.cardapio = cardapio;
        this.json = json;
        this.descontos = descontos;
    }

    @Transactional
    public Pedido criar(long cliente, Novo novo) {
        List<BigDecimal> precos = new ArrayList<>();
        Map<Long, Necessidade> consumo = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Linha linha : novo.itens()) {
            BigDecimal preco = cardapio.detalhe(linha.pratoId()).preco();
            precos.add(preco);
            total = total.add(preco.multiply(BigDecimal.valueOf(linha.quantidade())));
            acrescentar(consumo, linha.pratoId(), linha.quantidade());
        }
        validarEstoque(consumo);
        int desconto = descontos.consumir(novo.cupom());
        BigDecimal fator = BigDecimal.valueOf(100 - desconto, 2);
        try {
            long id = pedidos.criar(cliente, novo, total.multiply(fator).setScale(2, RoundingMode.HALF_UP),
                json.writeValueAsString(novo.endereco()));
            for (int i = 0; i < novo.itens().size(); i++) pedidos.adicionar(id, novo.itens().get(i), precos.get(i));
            pedidos.evento(id, cliente, Status.RECEBIDO);
            confirmarComEstoque(id, cliente, consumo);
            return detalhe(cabecalho(id, false));
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Falha ao serializar endereço", error);
        }
    }

    @Transactional(readOnly = true)
    public Pedido consultar(long id, Long cliente) {
        Cabecalho pedido = cabecalho(id, false);
        validarDono(pedido, cliente);
        return detalhe(pedido);
    }

    @Transactional(readOnly = true)
    public Page<Pedido> listar(Long cliente, Status status, LocalDate data, String canal, Pageable page) {
        Map<String, Object> filtro = new HashMap<>();
        if (cliente != null) filtro.put("cliente", cliente);
        if (status != null) filtro.put("status", status.name());
        if (canal != null && !canal.isBlank()) filtro.put("canal", canal.toUpperCase(Locale.ROOT));
        if (data != null) {
            filtro.put("inicio", data.atStartOfDay(FUSO).toOffsetDateTime());
            filtro.put("fim", data.plusDays(1).atStartOfDay(FUSO).toOffsetDateTime());
        }
        List<Pedido> dados = pedidos.ids(filtro, page.getPageSize(), page.getOffset()).stream()
            .map(id -> detalhe(cabecalho(id, false))).toList();
        return new PageImpl<>(dados, page, pedidos.total(filtro));
    }

    @Transactional(readOnly = true)
    public Page<Entrega> filaDeEntrega(long usuario, boolean historico, Pageable pagina) {
        List<Entrega> dados = pedidos.idsEntrega(usuario, historico, pagina.getPageSize(), pagina.getOffset()).stream()
            .map(id -> entrega(cabecalho(id, false), usuario)).toList();
        long total = pedidos.totalEntrega(usuario, historico);
        return new PageImpl<>(dados, pagina, total);
    }

    @Transactional
    public Entrega reservar(long id, long usuario) {
        Cabecalho pedido = cabecalho(id, true);
        if (pedido.status() != Status.PRONTO || (pedido.entregadorId() != null && pedido.entregadorId() != usuario))
            throw erro(HttpStatus.CONFLICT, "O pedido já foi reservado ou não está mais disponível");
        if (pedido.entregadorId() == null) pedidos.atribuirEntregador(id, usuario);
        return entrega(cabecalho(id, false), usuario);
    }

    @Transactional
    public Entrega retirar(long id, long usuario) {
        Cabecalho p = cabecalho(id, true);
        if ((p.status() != Status.PRONTO && p.status() != Status.SAIU_ENTREGA)
            || (p.entregadorId() != null && p.entregadorId() != usuario))
            throw erro(HttpStatus.CONFLICT, "O pedido não está disponível para retirada");
        if (p.entregadorId() == null) pedidos.atribuirEntregador(id, usuario);
        if (p.status() == Status.PRONTO) {
            pedidos.mudar(id, Status.SAIU_ENTREGA, null);
            pedidos.evento(id, usuario, Status.SAIU_ENTREGA);
        }
        return entrega(cabecalho(id, false), usuario);
    }

    @Transactional
    public void concluirEntrega(long id, long usuario) {
        Cabecalho p = cabecalho(id, true);
        if (p.entregadorId() == null || p.entregadorId() != usuario)
            throw erro(HttpStatus.NOT_FOUND, "Entrega não encontrada");
        if (p.status() == Status.FINALIZADO) return;
        if (p.status() != Status.SAIU_ENTREGA)
            throw erro(HttpStatus.CONFLICT, "O pedido não está em rota");
        pedidos.mudar(id, Status.FINALIZADO, null);
        pedidos.evento(id, usuario, Status.FINALIZADO);
    }

    private Entrega entrega(Cabecalho p, long usuario) {
        boolean minha = p.entregadorId() != null && p.entregadorId() == usuario;
        return new Entrega(p.id(), p.status(), minha, p.entregadorId() != null || p.status() != Status.PRONTO,
            minha && p.status() != Status.FINALIZADO ? endereco(p) : null,
            minha ? p.pagamento() : null, minha ? p.total() : null);
    }

    @Transactional
    public Pedido mudar(long id, long usuario, String role, Status destino) {
        Cabecalho pedido = cabecalho(id, true);
        boolean iniciarRecebido = pedido.status() == Status.RECEBIDO && destino == Status.EM_PREPARO;
        int atual = FLUXO.indexOf(pedido.status());
        if (!iniciarRecebido && (atual < 0 || atual >= FLUXO.size() - 1 || FLUXO.get(atual + 1) != destino))
            throw erro(HttpStatus.CONFLICT, "Mudança de status inválida");
        if (role.equals("COZINHEIRO") && destino != Status.EM_PREPARO && destino != Status.PRONTO)
            throw erro(HttpStatus.FORBIDDEN, "Status reservado à gerência");
        if (destino == Status.CONFIRMADO || iniciarRecebido) {
            Map<Long, Necessidade> consumo = new TreeMap<>();
            pedidos.itens(id).forEach(item -> acrescentar(consumo, item.pratoId(), item.quantidade()));
            validarEstoque(consumo);
            confirmarComEstoque(id, usuario, consumo);
        }
        if (destino != Status.CONFIRMADO) {
            pedidos.mudar(id, destino, null);
            pedidos.evento(id, usuario, destino);
        }
        return detalhe(cabecalho(id, false));
    }

    @Transactional
    public Pedido cancelar(long id, long usuario, String role, String motivo) {
        Cabecalho pedido = cabecalho(id, true);
        if (role.equals("CLIENTE")) validarDono(pedido, usuario);
        if (pedido.status() == Status.FINALIZADO || pedido.status() == Status.CANCELADO)
            throw erro(HttpStatus.CONFLICT, "Pedido já encerrado");
        if (pedido.status().ordinal() >= Status.EM_PREPARO.ordinal() && !List.of("ADMIN", "GERENTE").contains(role))
            throw erro(HttpStatus.FORBIDDEN, "Cancelamento reservado à gerência");
        pedidos.estornar(id, usuario);
        pedidos.mudar(id, Status.CANCELADO, motivo.strip());
        pedidos.evento(id, usuario, Status.CANCELADO);
        return detalhe(cabecalho(id, false));
    }

    private void confirmarComEstoque(long id, long usuario, Map<Long, Necessidade> consumo) {
        consumo.values().forEach(item -> pedidos.saida(id, usuario, item));
        pedidos.mudar(id, Status.CONFIRMADO, null);
        pedidos.evento(id, usuario, Status.CONFIRMADO);
    }

    private void acrescentar(Map<Long, Necessidade> consumo, long pratoId, int porcoes) {
        List<Necessidade> ficha = pedidos.ficha(pratoId, porcoes);
        if (ficha.isEmpty()) throw erro(HttpStatus.UNPROCESSABLE_ENTITY, "Prato sem ficha técnica");
        ficha.forEach(item -> consumo.merge(item.ingredienteId(), item, (a, b) ->
            new Necessidade(a.ingredienteId(), a.nome(), a.quantidade().add(b.quantidade()))));
    }

    private void validarEstoque(Map<Long, Necessidade> consumo) {
        consumo.keySet().forEach(pedidos::bloquearIngrediente);
        List<String> faltantes = consumo.values().stream()
            .filter(item -> !pedidos.ingredienteAtivo(item.ingredienteId()) || pedidos.saldo(item.ingredienteId()).compareTo(item.quantidade()) < 0)
            .map(Necessidade::nome).toList();
        if (!faltantes.isEmpty()) throw erro(HttpStatus.UNPROCESSABLE_ENTITY, "Estoque insuficiente: " + String.join(", ", faltantes));
    }

    private Cabecalho cabecalho(long id, boolean lock) {
        Cabecalho pedido = pedidos.buscar(id, lock);
        if (pedido == null) throw erro(HttpStatus.NOT_FOUND, "Pedido não encontrado");
        return pedido;
    }

    private void validarDono(Cabecalho pedido, Long cliente) {
        if (cliente != null && pedido.clienteId() != cliente)
            throw erro(HttpStatus.NOT_FOUND, "Pedido não encontrado");
    }

    private Pedido detalhe(Cabecalho p) {
        return new Pedido(p.id(), p.cliente(), p.data(), p.status(), p.total(), p.pagamento(),
            endereco(p), p.canal(), p.motivo(), pedidos.itens(p.id()), pedidos.timeline(p.id()));
    }

    private Endereco endereco(Cabecalho p) {
        try {
            return json.readValue(p.endereco(), Endereco.class);
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Endereço armazenado inválido", error);
        }
    }

    private static ResponseStatusException erro(HttpStatus status, String mensagem) {
        return new ResponseStatusException(status, mensagem);
    }
}
