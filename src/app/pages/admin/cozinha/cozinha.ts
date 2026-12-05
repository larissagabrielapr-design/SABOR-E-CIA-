import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { forkJoin } from 'rxjs';
import { SidebarComponent } from '../../../shared/sidebar/sidebar';
import { Pedido, PedidosService } from '../../../services/pedidos.service';

interface ItemCozinha { nome: string; feito: boolean; qtd: number; }
interface CartaoCozinha {
  id: number; tempo: number; urgencia: string; obs: string; itens: ItemCozinha[];
  status: 'CONFIRMADO' | 'EM_PREPARO';
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-cozinha',
  standalone: true,
  imports: [CommonModule, SidebarComponent],
  templateUrl: './cozinha.html',
  styleUrl: './cozinha.css'
})
export class CozinhaComponent implements OnInit {
  pedidos: CartaoCozinha[] = [];
  erro = '';
  carregando = false;
  alterando = false;

  constructor(private api: PedidosService) {}
  ngOnInit() { this.carregar(); }

  carregar() {
    this.carregando = true;
    this.erro = '';
    forkJoin([
      this.api.listar(0, { status: 'CONFIRMADO' }),
      this.api.listar(0, { status: 'EM_PREPARO' }),
    ]).subscribe({
      next: paginas => {
        this.pedidos = paginas.flatMap(pagina => pagina.content).map(pedido => this.cartao(pedido))
          .sort((a, b) => b.tempo - a.tempo);
        this.carregando = false;
      },
      error: () => { this.carregando = false; this.erro = 'Não foi possível carregar a fila.'; },
    });
  }

  private cartao(p: Pedido): CartaoCozinha {
    const tempo = Math.max(0, Math.floor((Date.now() - Date.parse(p.data)) / 60000));
    const anterior = this.pedidos.find(cartao => cartao.id === p.numero);
    return {
      id: p.numero, tempo, urgencia: tempo > 15 ? 'red' : tempo > 8 ? 'yellow' : 'green',
      obs: p.itens.map(item => item.observacoes).filter(Boolean).join(' · '),
      itens: p.itens.map((item, i) => ({ nome: item.nome, qtd: item.quantidade, feito: anterior?.itens[i]?.feito ?? false })),
      status: p.status === 'CONFIRMADO' ? 'CONFIRMADO' : 'EM_PREPARO',
    };
  }

  get urgentes() { return this.pedidos.filter(p => p.tempo > 15).length; }
  get emAndamento() { return this.pedidos.filter(p => p.status === 'EM_PREPARO').length; }

  toggleItem(item: ItemCozinha) { item.feito = !item.feito; }
  marcarTodos(p: CartaoCozinha) { p.itens.forEach(item => item.feito = true); }
  marcarPronto(p: CartaoCozinha) {
    if (this.alterando || (p.status === 'EM_PREPARO' && !this.todosConcluidos(p))) return;
    this.alterando = true;
    this.api.mudar(p.id, p.status === 'CONFIRMADO' ? 'EM_PREPARO' : 'PRONTO').subscribe({
      next: () => { this.alterando = false; this.carregar(); },
      error: erro => { this.alterando = false; this.erro = erro.error?.mensagem ?? 'Não foi possível atualizar o pedido.'; },
    });
  }

  itensConcluidos(p: CartaoCozinha) { return p.itens.filter(item => item.feito).length; }
  todosConcluidos(p: CartaoCozinha) { return p.itens.every(item => item.feito); }
  progresso(p: CartaoCozinha) { return Math.round(100 * this.itensConcluidos(p) / p.itens.length); }
}
