import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize, Observable } from 'rxjs';
import { BaseChartDirective, provideCharts } from 'ng2-charts';
import { BarController, BarElement, CategoryScale, Legend, LineController, LineElement, LinearScale, PointElement, Tooltip, ChartData } from 'chart.js';
import { SidebarComponent } from '../../../shared/sidebar/sidebar';
import { GestaoService } from '../../../services/gestao.service';
import { Ingrediente } from '../estoque/estoque';

interface Fornecedor {
  id: number; razaoSocial: string; cnpj: string; telefone: string; email: string; categorias: string; status: string;
}
interface Oferta {
  fornecedorId: number; fornecedor: string; ingredienteId: number; ingrediente: string; preco: number;
  unidade: string; precoPadrao: number; status: string;
}
interface Item { id: number; ingredienteId: number; nome: string; quantidade: number; preco: number; subtotal: number; }
interface Compra { id: number; fornecedorId: number; fornecedor: string; status: string; total: number; data: string; itens: Item[]; }
interface Historico { preco: number; unidade: string; data: string; }

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  standalone: true,
  selector: 'app-compras',
  imports: [CommonModule, FormsModule, BaseChartDirective, SidebarComponent],
  providers: [provideCharts({ registerables: [BarController, BarElement, CategoryScale, Legend, LineController, LineElement, LinearScale, PointElement, Tooltip] })],
  templateUrl: './compras.html',
  styleUrl: '../cardapio/cardapio.css',
})
export class ComprasComponent implements OnInit {
  fornecedores: Fornecedor[] = [];
  ingredientes: Ingrediente[] = [];
  catalogo: Oferta[] = [];
  cotacoes: Oferta[] = [];
  compras: Compra[] = [];
  fornecedor?: Fornecedor;
  selecionado = 0;
  ingrediente = 0;
  compra?: { id: number; fornecedorId: number; itens: { ingredienteId: number; quantidade: number }[] };
  recebimento?: { id: number; lotes: { itemId: number; nome: string; lote: string; validade: string }[] };
  oferta = { ingredienteId: 0, preco: 0, unidade: 'G' };
  unidades = ['G', 'ML', 'UN', 'KG', 'L'];
  historico?: ChartData<'line'>;
  tituloHistorico = '';
  erro = '';
  mensagem = '';
  ocupado = false;
  pagina = 0;
  paginas = 0;

  constructor(private api: GestaoService) {}
  ngOnInit() {
    this.carregarFornecedores();
    this.ler(this.api.todos<Ingrediente>('ingredientes'), dados => this.ingredientes = dados.filter(i => i.status === 'ATIVO'));
    this.carregarCompras();
  }

  carregarFornecedores() {
    this.ler(this.api.todos<Fornecedor>('fornecedores'), dados => this.fornecedores = dados);
  }

  carregarCompras(pagina = 0) {
    this.ler(this.api.pagina<Compra>('compras', pagina, 12), dados => {
      this.compras = dados.content; this.pagina = dados.page.number; this.paginas = dados.page.totalPages;
    });
  }

  abrirFornecedor(dado?: Fornecedor) {
    this.fornecedor = dado ? { ...dado } : { id: 0, razaoSocial: '', cnpj: '', telefone: '', email: '', categorias: '', status: 'ATIVO' };
  }

  salvarFornecedor(f: Fornecedor) {
    const { id, status, ...dados } = f;
    this.salvar(id ? this.api.editar('fornecedores/' + id, dados) : this.api.criar('fornecedores', dados),
      () => { this.fornecedor = undefined; this.carregarFornecedores(); });
  }

  desativarFornecedor(f: Fornecedor) {
    if (confirm('Desativar ' + f.razaoSocial + '?')) this.salvar(this.api.remover('fornecedores/' + f.id), () => this.carregarFornecedores());
  }

  carregarCatalogo() {
    this.historico = undefined;
    this.catalogo = [];
    if (this.selecionado) this.ler(this.api.todos<Oferta>('fornecedores/' + this.selecionado + '/catalogo'), dados => this.catalogo = dados);
  }

  salvarOferta() {
    if (!this.selecionado || !this.oferta.ingredienteId) return;
    this.salvar(this.api.criar('fornecedores/' + this.selecionado + '/catalogo', this.oferta), () => this.carregarCatalogo());
  }

  editarOferta(o: Oferta) {
    this.oferta = { ingredienteId: o.ingredienteId, preco: o.preco, unidade: o.unidade };
  }

  desativarOferta(o: Oferta) {
    this.salvar(this.api.remover('fornecedores/' + o.fornecedorId + '/catalogo/' + o.ingredienteId), () => this.carregarCatalogo());
  }

  cotar() {
    this.cotacoes = [];
    if (this.ingrediente) this.ler(this.api.todos<Oferta>('cotacao/' + this.ingrediente), dados => this.cotacoes = dados);
  }

  verHistorico(o: Oferta) {
    const caminho = 'fornecedores/' + o.fornecedorId + '/catalogo/' + o.ingredienteId + '/historico';
    this.ler(this.api.pagina<Historico>(caminho, 0, 30), dados => {
      const registros = [...dados.content].reverse();
      const unidades = [...new Set(registros.map(h => h.unidade))];
      this.tituloHistorico = o.ingrediente + ' · ' + o.fornecedor;
      this.historico = {
        labels: registros.map(h => new Date(h.data).toLocaleString('pt-BR')),
        datasets: unidades.map(unidade => ({
          label: 'Preço por ' + unidade, data: registros.map(h => h.unidade === unidade ? h.preco : null),
          borderColor: '#b9822d',
        })),
      };
    });
  }

  abrirCompra(c?: Compra) {
    if (!c && !this.selecionado) {
      this.erro = 'Selecione um fornecedor para criar a compra.';
      return;
    }
    if (c && this.selecionado !== c.fornecedorId) {
      this.selecionado = c.fornecedorId;
      this.carregarCatalogo();
    }
    this.compra = c ? { id: c.id, fornecedorId: c.fornecedorId, itens: c.itens.map(i => ({
      ingredienteId: i.ingredienteId, quantidade: i.quantidade,
    })) } : { id: 0, fornecedorId: this.selecionado, itens: [{ ingredienteId: 0, quantidade: 1 }] };
  }

  nomeUnidade(id: number) { return this.ingredientes.find(i => i.id === id)?.unidade ?? ''; }

  salvarCompra() {
    if (!this.compra) return;
    const { id, ...dados } = this.compra;
    this.salvar(id ? this.api.editar('compras/' + id, dados) : this.api.criar('compras', dados),
      () => { this.compra = undefined; this.carregarCompras(); });
  }

  enviar(c: Compra) { this.salvar(this.api.criar('compras/' + c.id + '/enviar', {}), () => this.carregarCompras(this.pagina)); }

  cancelar(c: Compra) {
    if (confirm('Cancelar compra #' + c.id + '?')) this.salvar(this.api.remover('compras/' + c.id), () => this.carregarCompras(this.pagina));
  }

  abrirRecebimento(c: Compra) {
    this.recebimento = { id: c.id, lotes: c.itens.map(i => ({ itemId: i.id, nome: i.nome, lote: '', validade: '' })) };
  }

  receber() {
    if (!this.recebimento) return;
    const { id, lotes } = this.recebimento;
    this.salvar(this.api.criar('compras/' + id + '/receber', { lotes: lotes.map(({ itemId, lote, validade }) =>
      ({ itemId, lote, validade })) }), () => { this.recebimento = undefined; this.carregarCompras(this.pagina); });
  }

  private ler<T>(acao: Observable<T>, next: (dados: T) => void) {
    acao.subscribe({ next, error: erro => this.erro = erro.error?.mensagem ?? 'Não foi possível carregar os dados.' });
  }

  private salvar(acao: Observable<unknown>, next: () => void) {
    if (this.ocupado) return;
    this.ocupado = true;
    this.erro = this.mensagem = '';
    acao.pipe(finalize(() => this.ocupado = false)).subscribe({
      next: () => { this.mensagem = 'Alteração salva.'; next(); },
      error: erro => this.erro = erro.error?.mensagem ?? 'Não foi possível salvar.',
    });
  }
}
