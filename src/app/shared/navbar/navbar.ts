import { ChangeDetectionStrategy, Component, HostListener } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './navbar.html',
  styleUrl: './navbar.css',
  providers: [AuthService]
})
export class NavbarComponent {
  menuMobileAberto = false;
  router: Router;
  auth: AuthService;
  menuAberto = false;

  constructor(router: Router, auth: AuthService) {
    this.router = router;
    this.auth = auth;
  }

  @HostListener('document:click', ['$event'])
  fecharMenu(event: any) {
    if (!event.target.closest('.perfil-menu')) {
      this.menuAberto = false;
    this.menuMobileAberto = false;
    }
  }

  getInicial(): string {
    return this.auth.getUsuarioLogado()?.nome?.[0]?.toUpperCase() || '?';
  }

  goHome() { this.router.navigate(['/']); this.menuAberto = false; }
  goLogin(cadastro = false) {
    this.router.navigate(['/login'], { queryParams: cadastro ? { aba: 'cadastro' } : {} });
  }
  goAdmin() {
    const perfil = this.auth.getUsuarioLogado()?.perfil;
    this.router.navigate([perfil === 'ENTREGADOR' ? '/entregas' : perfil === 'COZINHEIRO' ? '/admin/cozinha' : '/admin/dashboard']);
  }
  goPedidos() { this.router.navigate(['/meus-pedidos']); this.menuAberto = false; }
  goMeuPerfil() { this.router.navigate(['/perfil']); this.menuAberto = false; }
  sair() { this.auth.logout(); this.menuAberto = false; }

getNomeAbreviado(): string {
  const nome = this.auth.getUsuarioLogado()?.nome || '';
  return nome.split(' ')[0];
}

  scroll(id: string) {
    this.menuAberto = false;
    this.menuMobileAberto = false;
    if (this.router.url !== '/') {
      this.router.navigate(['/']).then(() => {
        setTimeout(() => document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' }), 100);
      });
    } else {
      document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' });
    }
  }
}
