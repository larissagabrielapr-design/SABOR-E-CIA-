import { Routes } from '@angular/router';
import { HomeComponent } from './pages/home/home';
import { LoginComponent } from './pages/login/login';
import { CheckoutComponent } from './pages/checkout/checkout';
import { AcompanharComponent } from './pages/acompanhar/acompanhar';
import { MeusPedidosComponent } from './pages/meus-pedidos/meus-pedidos';
import { PerfilComponent } from './pages/perfil/perfil';
import { authGuard, roleGuard } from './guards/auth.guard';

export const routes: Routes = [
  { path: '', component: HomeComponent },
  { path: 'login', component: LoginComponent },
  { path: 'checkout', component: CheckoutComponent, canActivate: [authGuard, roleGuard], data: { roles: ['CLIENTE'] } },
  { path: 'acompanhar/:id', component: AcompanharComponent, canActivate: [authGuard, roleGuard], data: { roles: ['CLIENTE'] } },
  { path: 'meus-pedidos', component: MeusPedidosComponent, canActivate: [authGuard, roleGuard], data: { roles: ['CLIENTE'] } },
  { path: 'perfil', component: PerfilComponent, canActivate: [authGuard] },
  { path: 'admin/dashboard', loadComponent: () => import('./pages/admin/dashboard/dashboard').then(m => m.DashboardComponent), canActivate: [authGuard, roleGuard], data: { roles: ['ADMIN', 'GERENTE'] } },
  { path: 'admin/cardapio', loadComponent: () => import('./pages/admin/cardapio/cardapio').then(m => m.CardapioComponent), canActivate: [authGuard, roleGuard], data: { roles: ['ADMIN', 'GERENTE'] } },
  { path: 'admin/pedidos', loadComponent: () => import('./pages/admin/pedidos/pedidos').then(m => m.PedidosComponent), canActivate: [authGuard, roleGuard], data: { roles: ['ADMIN', 'GERENTE', 'COZINHEIRO'] } },
  { path: 'admin/cozinha', loadComponent: () => import('./pages/admin/cozinha/cozinha').then(m => m.CozinhaComponent), canActivate: [authGuard, roleGuard], data: { roles: ['ADMIN', 'GERENTE', 'COZINHEIRO'] } },
  { path: 'admin/estoque', loadComponent: () => import('./pages/admin/estoque/estoque').then(m => m.EstoqueComponent), canActivate: [authGuard, roleGuard], data: { roles: ['ADMIN', 'GERENTE'] } },
  { path: 'admin/entregadores', loadComponent: () => import('./pages/entregadores/entregadores').then(m => m.EntregadoresComponent), canActivate: [authGuard, roleGuard], data: { roles: ['ADMIN'] } },
  { path: 'admin/analytics', loadComponent: () => import('./pages/admin/analytics/analytics').then(m => m.AnalyticsComponent), canActivate: [authGuard, roleGuard], data: { roles: ['ADMIN', 'GERENTE'] } },
  { path: 'admin/compras', loadComponent: () => import('./pages/admin/compras/compras').then(m => m.ComprasComponent), canActivate: [authGuard, roleGuard], data: { roles: ['ADMIN', 'GERENTE'] } },
  { path: 'admin/usuarios', loadComponent: () => import('./pages/admin/usuarios/usuarios').then(m => m.UsuariosComponent), canActivate: [authGuard, roleGuard], data: { roles: ['ADMIN'] } },
  { path: 'entregas', loadComponent: () => import('./pages/entregadores/rota-entregas').then(m => m.RotaEntregasComponent), canActivate: [authGuard, roleGuard], data: { roles: ['ENTREGADOR'] } },
  { path: '**', redirectTo: '' }
];
