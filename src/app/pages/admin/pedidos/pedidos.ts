import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { SidebarComponent } from '../../../shared/sidebar/sidebar';
import { AuthService } from '../../../services/auth.service';
import { fluxo, Pedido, PedidosService, rotulos, StatusPedido } from '../../../services/pedidos.service';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-pedidos',
  standalone: true,
  imports: [CommonModule, FormsModule, SidebarComponent],
  templateUrl: './pedidos.html',
  styleUrl: './pedidos.css'
})
export class PedidosComponent implements OnInit {
  pedidos: Pedido[] = [];
  rotulos = rotulos;
  status = [...fluxo, 'CANCELADO'] as StatusPedido[];
  filtro = '';
  data = '';
  canal = '';
  pagina = 0;
  paginas = 0;
  erro = '';
  carregando = false;
  alterando = false;
  motivo: Record<number, string> = {};

  constructor(private api: PedidosService, private auth: AuthService) {}

  ngOnInit() { this.carregar(0); }

  carregar(pagina: number) {
    this.carregando = true;
    this.erro = '';
    this.api.listar(pagina, {
      ...(this.filtro && { status: this.filtro }),
      ...(this.data && { data: this.data }),
      ...(this.canal && { canal: this.canal }),
    }).subscribe({
      next: resposta => {
        this.carregando = false;
        this.pedidos = resposta.content;
        this.pagina = resposta.page.number;
        this.paginas = resposta.page.totalPages;
      },
      error: () => { this.carregando = false; this.erro = 'Não foi possível carregar os pedidos.'; },
    });
  }

  proximo(p: Pedido): StatusPedido | undefined {
    if (p.status === 'CANCELADO') return undefined;
    const destino = fluxo[fluxo.indexOf(p.status) + 1];
    if (this.auth.getUsuarioLogado()?.perfil !== 'COZINHEIRO') return destino;
    return destino === 'EM_PREPARO' || destino === 'PRONTO' ? destino : undefined;
  }

  podeCancelar(p: Pedido) {
    return p.status !== 'FINALIZADO' && p.status !== 'CANCELADO' &&
      (this.auth.getUsuarioLogado()?.perfil !== 'COZINHEIRO' || ['RECEBIDO', 'CONFIRMADO'].includes(p.status));
  }

  avancar(p: Pedido, destino: StatusPedido) {
    if (!this.alterando) this.alterar(this.api.mudar(p.numero, destino));
  }

  cancelar(p: Pedido) {
    if (!this.alterando && this.motivo[p.numero]?.trim()) {
      this.alterar(this.api.cancelar(p.numero, this.motivo[p.numero]));
    }
  }

  private alterar(acao: ReturnType<PedidosService['mudar']>) {
    this.alterando = true;
    this.erro = '';
    acao.subscribe({
      next: () => { this.alterando = false; this.carregar(this.pagina); },
      error: erro => { this.alterando = false; this.erro = erro.error?.mensagem ?? 'Não foi possível atualizar o pedido.'; },
    });
  }
}
