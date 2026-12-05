import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize, Observable } from 'rxjs';
import { SidebarComponent } from '../../../shared/sidebar/sidebar';
import { GestaoService } from '../../../services/gestao.service';

export interface Ingrediente {
  id: number; nome: string; sku: string; unidade: string; minimo: number;
  custo: number; saldo: number; status: string;
}

interface Movimento {
  ingrediente: string; tipo: string; motivo: string; quantidade: number; data: string;
  lote?: string; validade?: string; usuario?: string; pedidoId?: number; compraId?: number;
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-estoque',
  standalone: true,
  imports: [CommonModule, FormsModule, SidebarComponent],
  templateUrl: './estoque.html',
  styleUrl: './estoque.css'
})
export class EstoqueComponent implements OnInit {
  busca = '';
  itens: Ingrediente[] = [];
  movimentos: Movimento[] = [];
  pagina = 0;
  paginas = 0;
  paginaMov = 0;
  paginasMov = 0;
  form?: Ingrediente;
  movimentacao?: {
    ingredienteId: number; nome: string; tipo: string; motivo: string;
    quantidade: number; lote: string; validade: string; custo: number;
  };
  unidades = ['G', 'ML', 'UN', 'KG', 'L'];
  perdas = ['DESPERDICIO', 'VENCIMENTO', 'QUEBRA', 'USO_INTERNO'];
  carregando = false;
  salvando = false;
  mensagem = '';
  erro = '';

  constructor(private api: GestaoService) {}

  ngOnInit() { this.carregar(); this.carregarMovimentos(0); }

  carregar(pagina = 0) {
    this.carregando = true;
    this.api.pagina<Ingrediente>('estoque/saldo', pagina, 24, { busca: this.busca.trim() })
      .pipe(finalize(() => this.carregando = false)).subscribe({
        next: resposta => { this.itens = resposta.content; this.pagina = resposta.page.number; this.paginas = resposta.page.totalPages; },
        error: () => this.erro = 'Não foi possível carregar o estoque.',
      });
  }

  carregarMovimentos(pagina: number) {
    this.api.pagina<Movimento>('estoque/movimentacao', pagina, 12).subscribe({
      next: resposta => { this.movimentos = resposta.content; this.paginaMov = resposta.page.number; this.paginasMov = resposta.page.totalPages; },
      error: () => this.erro = 'Não foi possível carregar as movimentações.',
    });
  }

  abrir(item?: Ingrediente) {
    this.form = item ? { ...item } : { id: 0, nome: '', sku: '', unidade: 'G', minimo: 0, custo: 0, saldo: 0, status: 'ATIVO' };
  }

  salvar() {
    if (!this.form || this.salvando) return;
    const { id, nome, sku, unidade, minimo, custo } = this.form;
    const dados = { nome, sku, unidade, minimo, custo };
    this.executar(id ? this.api.editar('ingredientes/' + id, dados) : this.api.criar('ingredientes', dados));
  }

  remover(item: Ingrediente) {
    if (!this.salvando && confirm('Desativar ' + item.nome + '?')) this.executar(this.api.remover('ingredientes/' + item.id));
  }

  abrirMovimento(item: Ingrediente, tipo: string) {
    this.movimentacao = { ingredienteId: item.id, nome: item.nome, tipo,
      motivo: tipo === 'ENTRADA' ? 'AJUSTE' : '', quantidade: 0, lote: '', validade: '', custo: item.custo };
  }

  registrar() {
    if (!this.movimentacao || this.salvando) return;
    const { ingredienteId, tipo, motivo, quantidade, lote, validade, custo } = this.movimentacao;
    this.executar(this.api.criar('estoque/movimentacao', {
      ingredienteId, tipo, motivo, quantidade, lote: lote || null, validade: validade || null,
      custo: tipo === 'ENTRADA' ? custo : null,
    }));
  }

  private executar(acao: Observable<unknown>) {
    this.salvando = true;
    this.erro = '';
    this.mensagem = '';
    acao.pipe(finalize(() => this.salvando = false)).subscribe({
      next: () => {
        this.mensagem = 'Alteração salva.';
        this.form = undefined;
        this.movimentacao = undefined;
        this.carregar(this.pagina);
        this.carregarMovimentos(0);
      },
      error: erro => this.erro = erro.error?.mensagem ?? 'Não foi possível salvar.',
    });
  }
}
