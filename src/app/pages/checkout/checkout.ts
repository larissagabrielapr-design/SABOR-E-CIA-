import { toDataURL } from 'qrcode';
import { ChangeDetectionStrategy, Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { CarrinhoService } from '../../services/carrinho.service';
import { NavbarComponent } from '../../shared/navbar/navbar';
import { HttpClient } from '@angular/common/http';

import { AuthService } from '../../services/auth.service';
import { PedidosService } from '../../services/pedidos.service';

import { environment } from '../../../environments/environment';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-checkout',
  standalone: true,
  imports: [CommonModule, FormsModule, NavbarComponent],
  templateUrl: './checkout.html',
  styleUrl: './checkout.css',
})
export class CheckoutComponent {
  etapa: number = 1;
  pagamento = '';
  pixChave = '';
  pixQr = '';
  pixMensagem = '';
  cartao = { numero: '', validade: '', codigo: '' };
  readonly pagamentos = [
    { id: 'pix', titulo: 'Pix', detalhe: 'QR Code e chave de teste após confirmar o pedido' },
    { id: 'cartao', titulo: 'Cartão de crédito', detalhe: 'Use um cartão de teste' },
    { id: 'debito', titulo: 'Cartão de débito', detalhe: 'Use um cartão de teste' },
    { id: 'entrega', titulo: 'Pagar na entrega', detalhe: 'Pagamento indicado como pendente' },
  ];

  get pagamentoTitulo() {
    return this.pagamentos.find(opcao => opcao.id === this.pagamento)?.titulo ?? '';
  }

  get pagamentoCartao() {
    return this.pagamento === 'cartao' || this.pagamento === 'debito';
  }

  selecionarPagamento(metodo: string) {
    this.pagamento = metodo;
    this.erroPagamento = '';
    this.erro = '';
    if (!this.pagamentoCartao) this.cartao = { numero: '', validade: '', codigo: '' };
  }

  private async gerarPix() {
    try {
      this.pixChave = crypto.randomUUID();
      this.pixQr = await toDataURL('SABOR-E-CIA|PIX-DEMONSTRACAO|' + this.pixChave,
        { width: 180, margin: 2 });
    } catch {
      this.pixMensagem = 'O QR Code está indisponível neste navegador.';
    }
  }

  async copiarChave() {
    try {
      await navigator.clipboard.writeText(this.pixChave);
      this.pixMensagem = 'Chave de teste copiada.';
    } catch {
      this.pixMensagem = 'Selecione a chave para copiar manualmente.';
    }
  }

  preencherCartaoTeste() {
    this.erroPagamento = '';
    this.cartao = { numero: '4242 4242 4242 4242', validade: '12/30', codigo: '123' };
  }

  private cartaoTesteValido() {
    return this.cartao.numero.replace(/\s/g, '') === '4242424242424242' &&
      this.cartao.validade === '12/30' && this.cartao.codigo === '123';
  }
  cupom = '';
  cupomAplicado = false;
  desconto = 0;
  pedidoFinalizado = false;
  numeroPedido = 0;

  endereco = {
    rua: '',
    numero: '',
    complemento: '',
    bairro: '',
    cidade: '',
    estado: '',
    cep: ''
  };

  enviando = false;
  erro = '';
  erroPagamento = '';

  constructor(
    public carrinho: CarrinhoService,
    private router: Router,
    private http: HttpClient,
    private auth: AuthService,
    private pedidos: PedidosService
  ) {
    if (this.carrinho.quantidade() === 0) {
      this.router.navigate(['/']);
    }

    const enderecoSalvo = this.auth.getUsuarioLogado()?.endereco;
    if (enderecoSalvo) this.endereco = { ...this.endereco, ...enderecoSalvo };
  }

  buscarCep() {
    const cep = this.endereco.cep.replace(/\D/g, '');

    if (cep.length !== 8) {
      return;
    }

    this.http
      .get(`https://viacep.com.br/ws/${cep}/json/`)
      .subscribe({
        next: (dados: any) => {
          if (dados.erro) {
            alert('CEP não encontrado!');
            return;
          }

          this.endereco.rua = dados.logradouro;
          this.endereco.bairro = dados.bairro;
          this.endereco.cidade = dados.localidade;
          this.endereco.estado = dados.uf;

        },
        error: () => {
          alert('Erro ao consultar CEP');
        }
      });
  }

  aplicarCupom() {
    if (!this.cupom.trim()) return;
    this.erro = '';
    this.http.get<{ desconto: number }>(environment.apiUrl + '/cupons/validar', { params: { codigo: this.cupom } })
      .subscribe({
        next: ({ desconto }) => { this.desconto = desconto; this.cupomAplicado = true; },
        error: erro => this.erro = erro.error?.mensagem ?? 'Não foi possível validar o cupom.',
      });
  }

  totalComDesconto() {
    const total = parseFloat(this.carrinho.total());
    return (total - (total * this.desconto / 100)).toFixed(2);
  }

  proximaEtapa() {
    if (this.etapa === 1) {
      if (!this.endereco.rua.trim() || !this.endereco.numero.trim() || !this.endereco.bairro.trim()
          || !this.endereco.cidade.trim() || !/^\d{5}-?\d{3}$/.test(this.endereco.cep.trim())) {
        alert('Preencha o endereço completo!');
        return;
      }
    }
    if (this.etapa === 2 && !this.pagamento) {
      this.erroPagamento = 'Selecione uma forma de pagamento.';
      return;
    }
    if (this.etapa === 2 && this.pagamentoCartao && !this.cartaoTesteValido()) {
      this.erroPagamento = 'Use os dados de demonstração indicados ou clique em “Preencher cartão de teste”.';
      return;
    }
    this.erro = '';

    this.erroPagamento = '';
    this.etapa++;
  }

  finalizarPedido() {
    if (this.enviando || this.pedidoFinalizado || this.etapa !== 3 || this.carrinho.quantidade() === 0) return;
    this.cartao = { numero: '', validade: '', codigo: '' };
    this.enviando = true;
    this.erro = '';
    this.pedidos.criar({
      endereco: this.endereco,
      pagamento: this.pagamento.toUpperCase(),
      cupom: this.cupomAplicado ? this.cupom : '',
      itens: this.carrinho.getItens().map(item => ({
        pratoId: item.id,
        quantidade: item.quantidade,
        observacoes: [item.observacao, item.removidos.length ? 'Sem ' + item.removidos.join(', ') : '']
          .filter(Boolean).join(' · '),
      })),
    }).subscribe({
      next: pedido => {
        this.numeroPedido = pedido.numero;
        this.pedidoFinalizado = true;
        this.carrinho.limpar();
        if (this.pagamento === 'pix') {
          void this.gerarPix();
        } else {
          this.acompanharPedido();
        }
      },
      error: erro => {
        this.erro = erro.error?.mensagem ?? 'Não foi possível confirmar o pedido.';
        this.enviando = false;
      },
    });
  }

  acompanharPedido() {
    this.router.navigate(['/acompanhar', this.numeroPedido]);
  }

  voltar() {
    if (this.etapa > 1) this.etapa--;
    else this.router.navigate(['/']);
  }

  totalNumerico() {
    return parseFloat(this.carrinho.total());
  }

  isEtapa1(): boolean {
    return this.etapa === 1;
  }

  isEtapa2(): boolean {
    return this.etapa === 2;
  }

  isEtapa3(): boolean {
    return this.etapa === 3;
  }
}
