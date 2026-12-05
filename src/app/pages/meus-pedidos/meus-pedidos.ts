import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { NavbarComponent } from '../../shared/navbar/navbar';
import { Pedido, PedidosService, rotulos } from '../../services/pedidos.service';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-meus-pedidos',
  standalone: true,
  imports: [CommonModule, RouterLink, NavbarComponent],
  templateUrl: './meus-pedidos.html',
  styleUrl: './meus-pedidos.css'
})
export class MeusPedidosComponent implements OnInit {
  pedidos: Pedido[] = [];
  pagina = 0;
  paginas = 0;
  carregando = true;
  erro = '';
  rotulos = rotulos;

  constructor(private api: PedidosService) {}

  ngOnInit() { this.carregar(0); }

  carregar(page: number) {
    this.carregando = true;
    this.erro = '';
    this.api.meus(page).subscribe({
      next: resposta => {
        this.pedidos = resposta.content;
        this.pagina = resposta.page.number;
        this.paginas = resposta.page.totalPages;
        this.carregando = false;
      },
      error: () => {
        this.erro = 'Não foi possível consultar seus pedidos.';
        this.carregando = false;
      },
    });
  }
}
