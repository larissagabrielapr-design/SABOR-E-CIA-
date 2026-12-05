import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Pedido, PedidosService, rotulos } from '../../services/pedidos.service';
import { AuthService } from '../../services/auth.service';
import { NavbarComponent } from '../../shared/navbar/navbar';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-perfil',
  standalone: true,
  imports: [CommonModule, FormsModule, NavbarComponent],
  templateUrl: './perfil.html',
  styleUrl: './perfil.css'
})
export class PerfilComponent implements OnInit {
  aba = 'dados';
  salvoMsg = '';

  dados = {
    nome: '',
    email: '',
    telefone: '',
    senhaAtual: '',
    novaSenha: '',
  };

  endereco = {
    rua: '',
    numero: '',
    complemento: '',
    bairro: '',
    cidade: '',
    cep: '',
    estado: ''
  };

  constructor(private auth: AuthService, private router: Router, private api: PedidosService) {}

  ngOnInit() {
    const user = this.auth.getUsuarioLogado();
    if (!user) { this.router.navigate(['/login']); return; }
    this.dados.nome = user.nome;
    this.dados.email = user.email;
    this.dados.telefone = user.telefone || '';
    if (user.endereco) this.endereco = { ...this.endereco, ...user.endereco };
  }

  getInicial() {
    return this.auth.getUsuarioLogado()?.nome?.[0]?.toUpperCase() || '?';
  }

  salvarDados() {
    this.salvar({
      nome: this.dados.nome,
      telefone: this.dados.telefone,
      endereco: this.auth.getUsuarioLogado()?.endereco,
      senhaAtual: this.dados.senhaAtual || undefined,
      novaSenha: this.dados.novaSenha || undefined,
    });
  }

  salvarEndereco() {
    const usuario = this.auth.getUsuarioLogado();
    if (!usuario) return;
    this.salvar({ nome: usuario.nome, telefone: usuario.telefone, endereco: this.endereco });
  }

  private salvar(dados: Parameters<AuthService['atualizarPerfil']>[0]) {
    this.auth.atualizarPerfil(dados).subscribe({
      next: () => {
        if (dados.novaSenha) {
          this.auth.limparSessao();
          this.router.navigate(['/login'], { queryParams: { senhaAtualizada: '1' } });
          return;
        }
        this.dados.senhaAtual = '';
        this.dados.novaSenha = '';
        this.mostrarSalvo();
      },
      error: erro => this.salvoMsg = erro.error?.mensagem ?? 'Não foi possível salvar.',
    });
  }

  mostrarSalvo() {
    this.salvoMsg = '✅ Salvo com sucesso!';
    setTimeout(() => this.salvoMsg = '', 2500);
  }

  pedidos: Pedido[] = [];
  rotulos = rotulos;

  abrirPedidos() {
    this.aba = 'pedidos';
    if (!this.auth.isEquipe()) this.api.meus(0).subscribe({
      next: resposta => this.pedidos = resposta.content,
      error: () => this.salvoMsg = 'Não foi possível consultar os pedidos.',
    });
  }
}
