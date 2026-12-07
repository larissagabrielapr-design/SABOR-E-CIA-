import { ChangeDetectionStrategy, Component, DestroyRef, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { forkJoin, timer } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { SidebarComponent } from '../../../shared/sidebar/sidebar';
import { Pedido, PedidosService } from '../../../services/pedidos.service';

type EtapaCozinha = 'RECEBIDO' | 'CONFIRMADO' | 'EM_PREPARO' | 'PRONTO';

interface Coluna {
  status: EtapaCozinha;
  titulo: string;
  proximo?: EtapaCozinha;
  acao?: string;
  pedidos: Pedido[];
  pagina: number;
  paginas: number;
  total: number;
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
  readonly colunas: Coluna[] = [
    { status: 'RECEBIDO', titulo: 'Recebidos', proximo: 'EM_PREPARO', acao: 'Iniciar preparo', pedidos: [], pagina: 0, paginas: 0, total: 0 },
    { status: 'CONFIRMADO', titulo: 'Confirmados', proximo: 'EM_PREPARO', acao: 'Iniciar preparo', pedidos: [], pagina: 0, paginas: 0, total: 0 },
    { status: 'EM_PREPARO', titulo: 'Em preparo', proximo: 'PRONTO', acao: 'Marcar como pronto', pedidos: [], pagina: 0, paginas: 0, total: 0 },
    { status: 'PRONTO', titulo: 'Prontos', pedidos: [], pagina: 0, paginas: 0, total: 0 },
  ];
  readonly itensFeitos = new Map<number, Set<number>>();
  erro = '';
  mensagem = '';
  carregando = false;
  alterando: number | null = null;

  private readonly destroy = inject(DestroyRef);
  constructor(private api: PedidosService) {}
  ngOnInit() {
    this.carregar();
    timer(10000, 10000).pipe(takeUntilDestroyed(this.destroy)).subscribe(() => {
      if (this.colunas.every(coluna => coluna.pagina === 0)) this.carregar();
    });
  }

  carregar() {
    if (this.carregando || this.alterando !== null) return;
    this.carregando = true;
    this.erro = '';
    forkJoin(this.colunas.map(coluna => this.api.listar(0, { status: coluna.status }))).subscribe({
      next: paginas => {
        paginas.forEach((dados, i) => this.preencher(this.colunas[i], dados));
        this.carregando = false;
      },
      error: () => { this.carregando = false; this.erro = 'Não foi possível carregar a fila. Tente atualizar.'; },
    });
  }

  paginar(coluna: Coluna, pagina: number) {
    if (this.carregando || this.alterando !== null) return;
    this.carregando = true;
    this.erro = '';
    this.api.listar(pagina, { status: coluna.status }).subscribe({
      next: dados => {
        this.preencher(coluna, dados);
        this.carregando = false;
      },
      error: () => { this.carregando = false; this.erro = 'Não foi possível carregar esta página.'; },
    });
  }

  private preencher(coluna: Coluna, dados: { content: Pedido[]; page: { number: number; totalPages: number; totalElements: number } }) {
    coluna.pedidos = dados.content;
    coluna.pagina = dados.page.number;
    coluna.paginas = dados.page.totalPages;
    coluna.total = dados.page.totalElements;
  }

  marcarItem(numero: number, indice: number, feito: boolean) {
    const itens = this.itensFeitos.get(numero) ?? new Set<number>();
    if (feito) itens.add(indice);
    else itens.delete(indice);
    this.itensFeitos.set(numero, itens);
  }

  marcarTodos(pedido: Pedido) {
    this.itensFeitos.set(pedido.numero, new Set(pedido.itens.map((_, indice) => indice)));
  }

  avancar(pedido: Pedido, coluna: Coluna) {
    if (!coluna.proximo || this.carregando || this.alterando !== null) return;
    this.alterando = pedido.numero;
    this.erro = this.mensagem = '';
    this.api.mudar(pedido.numero, coluna.proximo).subscribe({
      next: atualizado => {
        if (atualizado.status === 'PRONTO') this.itensFeitos.delete(pedido.numero);
        this.alterando = null;
        this.mensagem = 'Pedido #' + pedido.numero + ' atualizado.';
        this.carregar();
      },
      error: resposta => {
        this.alterando = null;
        this.erro = resposta.error?.mensagem ?? 'Não foi possível mudar o status. Atualize a fila e tente novamente.';
      },
    });
  }
}
