import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../services/auth.service';

import { GestaoService } from '../../services/gestao.service';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-sidebar',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive],
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.css'
})
export class SidebarComponent implements OnInit {
  alertas = 0;
  auth: AuthService;

  constructor(auth: AuthService, private api: GestaoService) {
    this.auth = auth;
  }

  ngOnInit() {
    if (this.podeGerenciar()) this.api.pagina('estoque/alertas', 0, 1).subscribe({
      next: dados => this.alertas = dados.page.totalElements,
      error: () => this.alertas = 0,
    });
  }

  podeGerenciar() {
    const perfil = this.auth.getUsuarioLogado()?.perfil;
    return perfil === 'ADMIN' || perfil === 'GERENTE';
  }

  links = [
    { nome: 'Dashboard', rota: 'dashboard', icone: '📊', acesso: 'gestao' },
    { nome: 'Cardápio', rota: 'cardapio', icone: '🍽', acesso: 'gestao' },
    { nome: 'Pedidos', rota: 'pedidos', icone: '📋', acesso: 'equipe' },
    { nome: 'Cozinha', rota: 'cozinha', icone: '👨‍🍳', acesso: 'equipe' },
    { nome: 'Estoque', rota: 'estoque', icone: '📦', acesso: 'gestao' },
    { nome: 'Entregadores', rota: 'entregadores', icone: '🛵', acesso: 'admin' },
    { nome: 'Analytics', rota: 'analytics', icone: '📈', acesso: 'gestao' },
    { nome: 'Compras', rota: 'compras', icone: '🛒', acesso: 'gestao' },
    { nome: 'Equipe', rota: 'usuarios', icone: '👥', acesso: 'admin' },
  ];

  get linksPermitidos() {
    return this.links.filter(item => item.acesso === 'equipe'
      || (item.acesso === 'gestao' && this.podeGerenciar())
      || (item.acesso === 'admin' && this.auth.isAdmin()));
  }
  sair() { this.auth.logout(); }
}
