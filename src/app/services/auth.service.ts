import { DOCUMENT } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { environment } from '../../environments/environment';

export interface Endereco {
  rua: string;
  numero: string;
  complemento: string;
  bairro: string;
  cidade: string;
  cep: string;
  estado?: string;
}

export interface Usuario {
  id: number;
  nome: string;
  email: string;
  perfil: 'ADMIN' | 'GERENTE' | 'COZINHEIRO' | 'ENTREGADOR' | 'CLIENTE';
  telefone?: string;
  endereco?: Endereco;
}

interface Sessao {
  token: string;
  expiraEm: number;
  usuario: Usuario;
}

const chave = 'sabor-sessao';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private browser = inject(DOCUMENT).defaultView;

  constructor(private http: HttpClient, private router: Router) {
    this.browser?.localStorage?.removeItem('usuarios');
    this.browser?.localStorage?.removeItem('usuarioLogado');
  }

  cadastrar(dados: { nome: string; email: string; senha: string; telefone: string; endereco: Endereco }) {
    return this.http.post<Sessao>(environment.apiUrl + '/auth/register', dados).pipe(tap(sessao => this.salvar(sessao)));
  }

  login(email: string, senha: string) {
    return this.http.post<Sessao>(environment.apiUrl + '/auth/login', { email, senha }).pipe(tap(sessao => this.salvar(sessao)));
  }

  private salvar(sessao: Sessao) {
    this.browser?.sessionStorage?.setItem(chave, JSON.stringify(sessao));
  }

  private sessao(): Sessao | null {
    try {
      const sessao: Sessao | null = JSON.parse(this.browser?.sessionStorage?.getItem(chave) ?? 'null');
      return sessao && sessao.expiraEm > Date.now() ? sessao : null;
    } catch {
      this.browser?.sessionStorage?.removeItem(chave);
      return null;
    }
  }

  token() { return this.sessao()?.token; }

  limparSessao() { this.browser?.sessionStorage?.removeItem(chave); }

  logout() {
    this.limparSessao();
    this.router.navigate(['/']);
  }

  getUsuarioLogado(): Usuario | null { return this.sessao()?.usuario ?? null; }

  atualizarPerfil(dados: Partial<Usuario> & { senhaAtual?: string; novaSenha?: string }) {
    const sessao = this.sessao();
    return this.http.put<Usuario>(environment.apiUrl + '/auth/perfil', dados)
      .pipe(tap(usuario => {
        if (sessao && this.token() === sessao.token) this.salvar({ ...sessao, usuario });
      }));
  }

  isEquipe() { return !!this.getUsuarioLogado() && this.getUsuarioLogado()?.perfil !== 'CLIENTE'; }

  isAdmin() { return this.getUsuarioLogado()?.perfil === 'ADMIN'; }

  isLogado() { return !!this.getUsuarioLogado(); }
}
