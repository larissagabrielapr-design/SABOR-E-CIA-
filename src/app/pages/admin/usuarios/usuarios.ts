import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize, Observable } from 'rxjs';
import { SidebarComponent } from '../../../shared/sidebar/sidebar';
import { GestaoService } from '../../../services/gestao.service';

interface UsuarioInterno { id: number; nome: string; email: string; perfil: string; ativo: boolean; }

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  standalone: true,
  selector: 'app-usuarios',
  imports: [CommonModule, FormsModule, SidebarComponent],
  templateUrl: './usuarios.html',
  styleUrl: '../cardapio/cardapio.css',
})
export class UsuariosComponent implements OnInit {
  usuarios: UsuarioInterno[] = [];
  form?: UsuarioInterno & { senha: string };
  pagina = 0;
  paginas = 0;
  ocupado = false;
  erro = '';
  mensagem = '';

  constructor(private api: GestaoService) {}
  ngOnInit() { this.carregar(); }

  carregar(pagina = 0) {
    this.api.pagina<UsuarioInterno>('usuarios', pagina, 16).subscribe({
      next: dados => { this.usuarios = dados.content; this.pagina = dados.page.number; this.paginas = dados.page.totalPages; },
      error: () => this.erro = 'Não foi possível listar a equipe.',
    });
  }

  abrir(usuario?: UsuarioInterno) {
    this.erro = '';
    this.form = { ...(usuario ?? { id: 0, nome: '', email: '', perfil: 'COZINHEIRO', ativo: true }), senha: '' };
  }

  salvar() {
    if (!this.form) return;
    const { id, senha, ...usuario } = this.form;
    const dados = { ...usuario, senha: senha || undefined };
    this.executar(id ? this.api.editar('usuarios/' + id, dados) : this.api.criar('usuarios', dados));
  }

  desativar(usuario: UsuarioInterno) {
    if (confirm('Desativar ' + usuario.nome + '?')) this.executar(this.api.remover('usuarios/' + usuario.id));
  }

  private executar(acao: Observable<unknown>) {
    if (this.ocupado) return;
    this.ocupado = true;
    this.erro = this.mensagem = '';
    acao.pipe(finalize(() => this.ocupado = false)).subscribe({
      next: () => { this.form = undefined; this.mensagem = 'Alteração salva.'; this.carregar(this.pagina); },
      error: erro => this.erro = erro.error?.mensagem ?? 'Não foi possível salvar.',
    });
  }
}
