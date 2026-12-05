import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';

import { GestaoService } from '../../services/gestao.service';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-sidebar',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.css'
})
export class SidebarComponent implements OnInit {
  alertas = 0;
  router: Router;
  auth: AuthService;

  constructor(router: Router, auth: AuthService, private api: GestaoService) {
    this.router = router;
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

  go(path: string) { this.router.navigate([path]); }
  isActive(path: string) { return this.router.url === path; }
  sair() { this.auth.logout(); }
}