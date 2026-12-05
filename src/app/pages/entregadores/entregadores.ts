import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin, Observable, finalize } from 'rxjs';
import { SidebarComponent } from '../../shared/sidebar/sidebar';
import { GestaoService } from '../../services/gestao.service';
import { Pedido, PedidosService } from '../../services/pedidos.service';

type Status = 'DISPONIVEL' | 'EM_ENTREGA' | 'OFFLINE';
interface Entregador { id: number; nome: string; telefone: string; veiculo: string; status: Status; }

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-entregadores',
  standalone: true,
  imports: [CommonModule, FormsModule, SidebarComponent],
  templateUrl: './entregadores.html',
  styleUrl: './entregadores.css'
})
export class EntregadoresComponent implements OnInit {
  showModal = false;
  nome = '';
  telefone = '';
  veiculo = 'Moto';
  entregadores: Entregador[] = [];
  entregas: Pedido[] = [];
  status = { DISPONIVEL: 'Disponível', EM_ENTREGA: 'Em entrega', OFFLINE: 'Offline' };
  classes = { DISPONIVEL: 'green', EM_ENTREGA: 'yellow', OFFLINE: 'red' };
  erro = '';
  ocupado = false;

  constructor(private gestao: GestaoService, private pedidos: PedidosService) {}
  ngOnInit() { this.carregar(); }

  carregar() {
    forkJoin([this.gestao.todos<Entregador>('entregadores'), this.pedidos.listar(0, { status: 'SAIU_ENTREGA' })]).subscribe({
      next: ([e, p]) => { this.entregadores = e; this.entregas = p.content; },
      error: () => this.erro = 'Não foi possível carregar as entregas.',
    });
  }

  adicionar() {
    this.salvar(this.gestao.criar('entregadores', { nome: this.nome, telefone: this.telefone, veiculo: this.veiculo }), () => {
      this.nome = this.telefone = '';
      this.veiculo = 'Moto';
      this.showModal = false;
    });
  }

  remover(e: Entregador) {
    if (confirm('Remover ' + e.nome + '?')) this.salvar(this.gestao.remover('entregadores/' + e.id));
  }

  toggleStatus(e: Entregador) {
    const fluxo: Status[] = ['DISPONIVEL', 'EM_ENTREGA', 'OFFLINE'];
    this.salvar(this.gestao.editar('entregadores/' + e.id, { status: fluxo[(fluxo.indexOf(e.status) + 1) % fluxo.length] }));
  }

  private salvar(acao: Observable<unknown>, depois?: () => void) {
    if (this.ocupado) return;
    this.ocupado = true;
    this.erro = '';
    acao.pipe(finalize(() => this.ocupado = false)).subscribe({
      next: () => { depois?.(); this.carregar(); },
      error: erro => this.erro = erro.error?.mensagem ?? 'Não foi possível salvar.',
    });
  }
}
