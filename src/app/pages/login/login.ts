import { CepService } from '../../services/cep.service';
import { ChangeDetectionStrategy, Component, DestroyRef, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize, Observable, Subscription } from 'rxjs';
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
  etapa: 1 | 2 = 1;
  email = '';
  senha = '';
  nome = '';
  telefone = '';
  endereco = { rua: '', numero: '', complemento: '', bairro: '', cidade: '', estado: '', cep: '' };
  cepMensagem = '';
  buscandoCep = false;
  private consultaCep?: Subscription;
  private cepService = inject(CepService);
  private destroy = inject(DestroyRef);
  erro = '';
  sucesso = '';
  enviando = false;

  constructor(private router: Router, private rota: ActivatedRoute, private auth: AuthService) {
    this.destroy.onDestroy(() => this.consultaCep?.unsubscribe());
    this.rota.queryParamMap.subscribe(params => {
      this.tab = params.get('aba') === 'cadastro' ? 'register' : 'login';
      this.sucesso = params.get('senhaAtualizada') === '1' ? 'Senha atualizada. Entre novamente.' : '';
    });
  }

  entrar() {
    this.enviar(this.auth.login(this.email.trim(), this.senha));
  }

  buscarCep() {
    const cep = this.endereco.cep.replace(/\D/g, '').slice(0, 8);
    this.endereco.cep = cep.length > 5 ? cep.slice(0, 5) + '-' + cep.slice(5) : cep;
    this.consultaCep?.unsubscribe();
    this.buscandoCep = false;
    this.cepMensagem = '';
    if (cep.length !== 8) return;
    this.buscandoCep = true;
    this.consultaCep = this.cepService.buscar(cep).pipe(finalize(() => this.buscandoCep = false)).subscribe({
      next: endereco => {
        if (!endereco) {
          this.cepMensagem = 'CEP não encontrado. Confira o número ou preencha o endereço.';
          return;
        }
        Object.assign(this.endereco, endereco);
        this.cepMensagem = endereco.rua && endereco.bairro
          ? 'Endereço encontrado. Informe o número e o complemento, se houver.'
          : 'Cidade e estado encontrados. Complete os campos de endereço.';
      },
      error: () => this.cepMensagem = 'Consulta indisponível. Você pode preencher o endereço.',
    });
  }

  mudarEtapa(etapa: 1 | 2) {
    this.etapa = etapa;
    this.erro = '';
  }

  cadastrar() {
    if (this.buscandoCep) return;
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
          : usuario.perfil === 'ENTREGADOR' ? '/entregas'
          : ['ADMIN', 'GERENTE'].includes(usuario.perfil) ? '/admin/dashboard'
          : usuario.perfil === 'CLIENTE' && checkout ? '/checkout' : '/';
        this.router.navigate([destino]);
      },
      error: erro => this.erro = erro.error?.mensagem ?? 'Não foi possível acessar o servidor.',
    });
  }

  voltar() { this.router.navigate(['/']); }
}
