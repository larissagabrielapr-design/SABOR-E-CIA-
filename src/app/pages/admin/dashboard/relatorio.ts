import { RouterLink } from '@angular/router';
import { Pedido, PedidosService, rotulos } from '../../../services/pedidos.service';
import { ChangeDetectionStrategy, Component, Input, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { BaseChartDirective, provideCharts } from 'ng2-charts';
import { BarController, BarElement, CategoryScale, Legend, LineController, LineElement, LinearScale, PointElement, Tooltip, ChartData, ChartOptions } from 'chart.js';
import { finalize, forkJoin } from 'rxjs';
import { GestaoService } from '../../../services/gestao.service';
import { Ingrediente } from '../estoque/estoque';

interface Resumo { faturamento: number; totalPedidos: number; ticketMedio: number; foodCostMedio: number; }
interface Ranking { nome: string; quantidade: number; }
interface Venda { data: string; total: number; pedidos: number; }

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  standalone: true,
  selector: 'app-relatorio',
  imports: [CommonModule, FormsModule, BaseChartDirective, RouterLink],
  providers: [provideCharts({ registerables: [BarController, BarElement, CategoryScale, Legend, LineController, LineElement, LinearScale, PointElement, Tooltip] })],
  templateUrl: './relatorio.html',
  styleUrls: ['./dashboard.css', './relatorio.css'],
})
export class RelatorioComponent implements OnInit {
  @Input() titulo = 'Dashboard';
  periodo = 'HOJE';
  carregando = false;
  erro = '';
  resumo?: Resumo;
  ranking?: ChartData<'bar'>;
  serie?: ChartData<'line'>;
  vendas: Venda[] = [];
  maisVendidos: Ranking[] = [];
  recentes: Pedido[] = [];
  rotulos = rotulos;
  fila = { aguardando: 0, preparo: 0, pronto: 0 };
  alertas: Ingrediente[] = [];
  totalAlertas = 0;
  opcoes: ChartOptions = { responsive: true, maintainAspectRatio: false, scales: { y: { beginAtZero: true } } };

  constructor(private api: GestaoService, private pedidos: PedidosService) {}
  ngOnInit() { this.carregar(); }

  carregar() {
    if (this.carregando) return;
    this.carregando = true;
    this.erro = '';
    const periodo = '?periodo=' + this.periodo;
    forkJoin({
      resumo: this.api.get<Resumo>('dashboard/resumo' + periodo),
      ranking: this.api.get<Ranking[]>('dashboard/top-pratos' + periodo),
      vendas: this.api.get<Venda[]>('dashboard/vendas' + periodo),
      alertas: this.api.pagina<Ingrediente>('estoque/alertas', 0, 12),
      recentes: this.pedidos.listar(0),
      aguardando: this.pedidos.listar(0, { status: 'RECEBIDO' }),
      preparo: this.pedidos.listar(0, { status: 'EM_PREPARO' }),
      prontos: this.pedidos.listar(0, { status: 'PRONTO' }),
    }).pipe(finalize(() => this.carregando = false)).subscribe({
      next: dados => {
        this.resumo = dados.resumo;
        this.alertas = dados.alertas.content;
        this.totalAlertas = dados.alertas.page.totalElements;
        this.vendas = dados.vendas;
        this.recentes = dados.recentes.content.slice(0, 6);
        this.maisVendidos = dados.ranking;
        this.fila = {
          aguardando: dados.aguardando.page.totalElements,
          preparo: dados.preparo.page.totalElements,
          pronto: dados.prontos.page.totalElements,
        };
        this.ranking = { labels: dados.ranking.map(i => i.nome),
          datasets: [{ label: 'Porções vendidas', data: dados.ranking.map(i => i.quantidade), backgroundColor: '#507644' }] };
        this.serie = { labels: dados.vendas.map(v => v.data.split('-').reverse().join('/')),
          datasets: [{ label: 'Faturamento (R$)', data: dados.vendas.map(v => v.total), borderColor: '#507644' }] };
      },
      error: () => this.erro = 'Não foi possível carregar o painel.',
    });
  }
}
