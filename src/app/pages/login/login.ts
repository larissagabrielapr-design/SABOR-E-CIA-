import { ChangeDetectionStrategy, Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize, Observable } from 'rxjs';
import { AuthService, Usuario } from '../../services/auth.service';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './login.html',
  styleUrl: './login.css'
})
export class LoginComponent {
  tab = 'login';
  email = '';
  senha = '';
  nome = '';
  telefone = '';
  endereco = { rua: '', numero: '', complemento: '', bairro: '', cidade: '', cep: '' };
  erro = '';
  sucesso = '';
  enviando = false;

  constructor(private router: Router, private rota: ActivatedRoute, private auth: AuthService) {
    this.rota.queryParamMap.subscribe(params => {
      this.tab = params.get('aba') === 'cadastro' ? 'register' : 'login';
      this.sucesso = params.get('senhaAtualizada') === '1' ? 'Senha atualizada. Entre novamente.' : '';
    });
  }

  entrar() {
    this.enviar(this.auth.login(this.email.trim(), this.senha));
  }

  cadastrar() {
    this.enviar(this.auth.cadastrar({
      nome: this.nome.trim(),
      email: this.email.trim(),
      senha: this.senha,
      telefone: this.telefone.trim(),
      endereco: this.endereco,
    }));
  }

  private enviar(pedido: Observable<{ usuario: Usuario }>) {
    if (this.enviando) return;
    this.enviando = true;
    this.erro = '';
    pedido.pipe(finalize(() => this.enviando = false)).subscribe({
      next: ({ usuario }) => {
        this.senha = '';
        const checkout = this.rota.snapshot.queryParamMap.get('destino') === 'checkout';
        const destino = usuario.perfil === 'COZINHEIRO' ? '/admin/cozinha'
          : ['ADMIN', 'GERENTE'].includes(usuario.perfil) ? '/admin/dashboard'
          : usuario.perfil === 'CLIENTE' && checkout ? '/checkout' : '/';
        this.router.navigate([destino]);
      },
      error: erro => this.erro = erro.error?.mensagem ?? 'Não foi possível acessar o servidor.',
    });
  }

  voltar() { this.router.navigate(['/']); }
}
