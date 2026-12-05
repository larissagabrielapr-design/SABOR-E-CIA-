import { ChangeDetectionStrategy, Component, DestroyRef, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, EMPTY, exhaustMap, timer } from 'rxjs';
import { NavbarComponent } from '../../shared/navbar/navbar';
import { fluxo, Pedido, PedidosService, rotulos } from '../../services/pedidos.service';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-acompanhar',
  standalone: true,
  imports: [CommonModule, FormsModule, NavbarComponent],
  templateUrl: './acompanhar.html',
  styleUrl: './acompanhar.css'
})
export class AcompanharComponent implements OnInit {
  private destroyRef = inject(DestroyRef);
  numeroPedido = 0;
  pedido?: Pedido;
  erro = '';
  motivo = '';
  enviando = false;
  rotulos = rotulos;
  etapas = fluxo.map((status, indice) => ({
    status, titulo: rotulos[status], icone: ['✓', '✓', '👨‍🍳', '✓', '🛵', '🏠'][indice],
  }));

  constructor(private route: ActivatedRoute, private router: Router, private api: PedidosService) {}

  get etapaAtual() {
    return this.pedido ? this.etapas.findIndex(etapa => etapa.status === this.pedido?.status) : -1;
  }

  tempo(status: string) {
    return this.pedido?.timeline.find(evento => evento.status === status)?.data;
  }

  ngOnInit() {
    this.numeroPedido = Number(this.route.snapshot.paramMap.get('id'));
    timer(0, 5000).pipe(
      exhaustMap(() => this.api.status(this.numeroPedido).pipe(catchError(error => {
        this.erro = error.error?.mensagem ?? 'Não foi possível consultar o pedido.';
        return EMPTY;
      }))),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe(pedido => {
      this.erro = '';
      this.pedido = pedido;
    });
  }

  cancelar() {
    if (!this.motivo.trim() || this.enviando) return;
    this.enviando = true;
    this.api.cancelarMeu(this.numeroPedido, this.motivo).subscribe({
      next: pedido => { this.pedido = pedido; this.enviando = false; },
      error: erro => {
        this.erro = erro.error?.mensagem ?? 'Não foi possível cancelar o pedido.';
        this.enviando = false;
      },
    });
  }

  voltar() { this.router.navigate(['/']); }
}
