import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { NavbarComponent } from '../../shared/navbar/navbar';
import { CarrinhoService } from '../../services/carrinho.service';

import { CardapioService, PratoPublico } from '../../services/cardapio.service';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, FormsModule, NavbarComponent],
  templateUrl: './home.html',
  styleUrl: './home.css',
  
})
export class HomeComponent implements OnInit {
  busca = '';
  categoriaAtiva = 'Todos';
  modalAberto = false;
  pratoSelecionado: PratoPublico | null = null;
  ingredientesRemovidos: string[] = [];
  observacao = '';
  carrinhoAberto = false;
  qtdModal = 1;

  carregando = true;
  erroCardapio = '';
  categorias = ['Todos'];
  pratos: PratoPublico[] = [];

  constructor(private router: Router, public carrinho: CarrinhoService, private cardapio: CardapioService) {}

  ngOnInit() { this.carregarCardapio(); }

  carregarCardapio() {
    this.carregando = true;
    this.erroCardapio = '';
    this.cardapio.getCardapio().subscribe({
      next: pratos => {
        this.pratos = pratos;
        this.categorias = ['Todos', ...new Set(pratos.map(prato => prato.categoria))];
        this.carregando = false;
      },
      error: () => {
        this.erroCardapio = 'Não foi possível carregar o cardápio.';
        this.carregando = false;
      },
    });
  }

  depoimentos = [
    { nome: 'Ana Silva', texto: 'Melhor restaurante da cidade! A Picanha na Brasa é simplesmente divina. Voltarei sempre!', data: 'Março 2026' },
    { nome: 'Carlos Mendes', texto: 'Atendimento impecável e comida de altíssima qualidade. O Risoto de Camarão é incrível!', data: 'Abril 2026' },
    { nome: 'Julia Costa', texto: 'A experiência gastronômica mais completa que já tive. Recomendo de olhos fechados!', data: 'Maio 2026' },
  ];

  scrollTo(id: string) {
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' });
  }

  pratosFiltrados() {
    return this.pratos.filter(p => {
      const matchCat = this.categoriaAtiva === 'Todos' || p.categoria === this.categoriaAtiva;
      const matchBusca = p.nome.toLowerCase().includes(this.busca.toLowerCase());
      return matchCat && matchBusca;
    });
  }

  abrirModal(prato: PratoPublico) {
    this.pratoSelecionado = prato;
    this.ingredientesRemovidos = [];
    this.observacao = '';
    this.qtdModal = 1;
    this.modalAberto = true;
  }

  toggleIngrediente(ing: string) {
    const idx = this.ingredientesRemovidos.indexOf(ing);
    if (idx >= 0) this.ingredientesRemovidos.splice(idx, 1);
    else this.ingredientesRemovidos.push(ing);
  }

  adicionarAoCarrinho() {
    const prato = this.pratoSelecionado;
    if (!prato) return;
    this.carrinho.adicionar({
      id: prato.id,
      nome: prato.nome,
      preco: prato.preco,
      foto: prato.foto,
      quantidade: this.qtdModal,
      ingredientes: prato.ingredientes,
      removidos: this.ingredientesRemovidos,
      observacao: this.observacao
    });
    this.modalAberto = false;
    this.carrinhoAberto = true;
  }

  irParaCheckout() {
    this.carrinhoAberto = false;
    this.router.navigate(['/checkout']);
  }

  aumentarQtd() { this.qtdModal++; }
diminuirQtd() { if (this.qtdModal > 1) this.qtdModal--; }
}