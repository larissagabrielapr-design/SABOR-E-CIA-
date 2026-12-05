import { ChangeDetectionStrategy, Component, DestroyRef, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, debounceTime, finalize, forkJoin, Observable, of, switchMap } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { GestaoService } from '../../../services/gestao.service';
import { Ingrediente } from '../estoque/estoque';

interface Categoria { id: number; nome: string; descricao: string; ordem: number; status: string; }
interface Prato {
  id: number; categoriaId: number; categoria: string; nome: string; descricao: string; foto: string;
  preco: number; minutos: number; status: string; destaque: boolean;
}
interface Linha { ingredienteId: number; quantidade: number; fatorCorrecao: number; }
interface Ficha { rendimento: number; modoPreparo: string; itens: Linha[]; }
interface Custo { custo: number; foodCost: number; cor: string; aviso?: string; }

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-gestao-cardapio',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './gestao-cardapio.html',
  styleUrl: './cardapio.css',
})
export class GestaoCardapioComponent implements OnInit {
  pratos: Prato[] = [];
  categorias: Categoria[] = [];
  ingredientes: Ingrediente[] = [];
  prato?: Prato;
  categoria?: Categoria;
  fichaPrato?: Prato;
  custo?: Custo;
  filtro = 0;
  pagina = 0;
  paginas = 0;
  erro = '';
  mensagem = '';
  ocupado = false;

  private fb = inject(NonNullableFormBuilder);
  private destroy = inject(DestroyRef);

  ficha = this.fb.group({
    rendimento: [1, [Validators.required, Validators.min(1)]],
    modoPreparo: [''],
    itens: this.fb.array([this.linha()]),
  });

  constructor(private api: GestaoService) {}
  ngOnInit() {
    this.carregarConfiguracao();
    this.carregar();
    this.ficha.valueChanges.pipe(
      debounceTime(300),
      switchMap(() => {
        const prato = this.fichaPrato;
        if (!prato || this.ficha.invalid || !this.ficha.controls.itens.length) return of(undefined);
        return this.api.criar<Custo>('pratos/' + prato.id + '/custo', this.ficha.getRawValue())
          .pipe(catchError(() => of(undefined)));
      }),
      takeUntilDestroyed(this.destroy),
    ).subscribe(custo => this.custo = custo);
  }

  private carregarConfiguracao() {
    forkJoin([this.api.todos<Categoria>('categorias'), this.api.todos<Ingrediente>('ingredientes')]).subscribe({
      next: ([categorias, ingredientes]) => {
        this.categorias = categorias;
        this.ingredientes = ingredientes.filter(i => i.status === 'ATIVO');
      },
      error: erro => this.falha(erro),
    });
  }

  carregar(page = 0) {
    this.api.pagina<Prato>('pratos', page, 16, this.filtro ? { categoria: String(this.filtro) } : {}).subscribe({
      next: r => { this.pratos = r.content; this.pagina = r.page.number; this.paginas = r.page.totalPages; },
      error: erro => this.falha(erro),
    });
  }

  novoPrato(p?: Prato) {
    this.erro = '';
    this.prato = p ? { ...p } : {
      id: 0, categoriaId: this.categorias.find(c => c.status === 'ATIVO')?.id ?? 0, categoria: '',
      nome: '', descricao: '', foto: '', preco: 0, minutos: 15, status: 'INATIVO', destaque: false,
    };
  }

  novaCategoria(c?: Categoria) {
    this.erro = '';
    this.categoria = c ? { ...c } : { id: 0, nome: '', descricao: '', ordem: 0, status: 'ATIVO' };
  }

  destacar(p: Prato) { this.salvarPrato({ ...p, destaque: !p.destaque }, false); }

  salvarPrato(p: Prato, fechar = true) {
    const { id, categoria, ...dados } = p;
    const acao = id ? this.api.editar('pratos/' + id, dados) : this.api.criar('pratos', dados);
    this.executar(acao, () => {
      if (fechar) this.prato = undefined;
      this.carregar(this.pagina);
    });
  }

  salvarCategoria(c: Categoria) {
    const { id, status, ...dados } = c;
    const acao = id ? this.api.editar('categorias/' + id, dados) : this.api.criar('categorias', dados);
    this.executar(acao, () => { this.categoria = undefined; this.carregarConfiguracao(); this.carregar(this.pagina); });
  }

  desativarPrato(p: Prato) {
    if (confirm('Desativar ' + p.nome + '?')) this.executar(this.api.remover('pratos/' + p.id), () => this.carregar(this.pagina));
  }

  desativarCategoria(c: Categoria) {
    if (confirm('Desativar ' + c.nome + ' e ocultar os pratos da categoria?')) {
      this.executar(this.api.remover('categorias/' + c.id), () => { this.carregarConfiguracao(); this.carregar(this.pagina); });
    }
  }

  abrirFicha(p: Prato) {
    this.erro = '';
    this.custo = undefined;
    const caminho = 'pratos/' + p.id;
    this.api.get<Ficha>(caminho + '/ficha').pipe(catchError(erro => {
      if (erro.status !== 404) throw erro;
      return of({ rendimento: 1, modoPreparo: '', itens: [] });
    })).subscribe({
      next: f => {
        this.ficha.controls.itens.clear();
        for (const item of f.itens) this.ficha.controls.itens.push(this.linha(item));
        if (!f.itens.length) this.adicionarLinha();
        this.ficha.patchValue({ rendimento: f.rendimento, modoPreparo: f.modoPreparo ?? '' });
        this.fichaPrato = p;
        if (f.itens.length) this.consultarCusto(p);
      },
      error: erro => this.falha(erro),
    });
  }

  unidade(id: number) { return this.ingredientes.find(i => i.id === id)?.unidade ?? ''; }

  adicionarLinha() { this.ficha.controls.itens.push(this.linha()); }

  private linha(item?: Linha) {
    return this.fb.group({
      ingredienteId: [item?.ingredienteId ?? 0, [Validators.required, Validators.min(1)]],
      quantidade: [item?.quantidade ?? 0, [Validators.required, Validators.min(0.0001)]],
      fatorCorrecao: [item?.fatorCorrecao ?? 1, [Validators.required, Validators.min(1)]],
    });
  }

  salvarFicha(p: Prato) {
    if (this.ficha.invalid || !this.ficha.controls.itens.length) return;
    this.executar(this.api.editar('pratos/' + p.id + '/ficha', this.ficha.getRawValue()), () => this.consultarCusto(p));
  }

  private consultarCusto(p: Prato) {
    this.api.get<Custo>('pratos/' + p.id + '/custo').subscribe({
      next: custo => this.custo = custo,
      error: erro => this.falha(erro),
    });
  }

  private executar(acao: Observable<unknown>, depois: () => void) {
    if (this.ocupado) return;
    this.ocupado = true;
    this.erro = this.mensagem = '';
    acao.pipe(finalize(() => this.ocupado = false)).subscribe({
      next: () => { this.mensagem = 'Alteração salva.'; depois(); },
      error: erro => this.falha(erro),
    });
  }

  private falha(erro: { error?: { mensagem?: string } }) {
    this.erro = erro.error?.mensagem ?? 'Não foi possível concluir a operação.';
  }
}
