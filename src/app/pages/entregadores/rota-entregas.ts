import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subscription, timer } from 'rxjs';
import { CurrencyPipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, inject, OnInit } from '@angular/core';
import { environment } from '../../../environments/environment';
import { AuthService, Endereco } from '../../services/auth.service';

interface Entrega {
  numero: number;
  status: 'PRONTO' | 'SAIU_ENTREGA' | 'FINALIZADO';
  minha: boolean;
  reservada: boolean;
  endereco: Endereco | null;
  pagamento: string | null;
  total: number | null;
}
interface PaginaEntregas { content: Entrega[]; page: { number: number; totalPages: number }; }

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [CurrencyPipe],
  templateUrl: './rota-entregas.html',
  styleUrl: './rota-entregas.css',
})
export class RotaEntregasComponent implements OnInit {
  private http = inject(HttpClient);
  private destroyRef = inject(DestroyRef);
  auth = inject(AuthService);
  entregas: Entrega[] = [];
  pagina = 0;
  totalPaginas = 0;
  carregando = false;
  enviando = false;
  erro = '';
  erroAcao = '';
  historico = false;
  private consultando = false;
  private consulta?: Subscription;

  ngOnInit() {
    this.carregar(0);
    timer(2000, 2000).pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      if (!this.historico && !this.enviando && document.visibilityState === 'visible') this.carregar(this.pagina, false);
    });
  }

  abrirHistorico(historico: boolean) {
    if (this.enviando || this.historico === historico) return;
    this.historico = historico;
    this.entregas = [];
    this.pagina = 0;
    this.totalPaginas = 0;
    this.erroAcao = '';
    this.carregar(0);
  }

  carregar(pagina: number, mostrarCarregamento = true) {
    if (this.consultando && !mostrarCarregamento) return;
    this.consulta?.unsubscribe();
    this.consultando = true;
    this.carregando = mostrarCarregamento;
    if (mostrarCarregamento) this.erro = '';
    this.consulta = this.http.get<PaginaEntregas>(environment.apiUrl + '/entregas', {
      params: { page: pagina, historico: this.historico },
    }).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: resposta => {
        this.erro = '';
        this.entregas = resposta.content;
        this.pagina = resposta.page.number;
        this.totalPaginas = resposta.page.totalPages;
        this.carregando = this.consultando = false;
        if (!this.entregas.length && this.pagina > 0) this.carregar(this.pagina - 1);
      },
      error: () => {
        this.erro = 'Não foi possível consultar as entregas.';
        this.carregando = this.consultando = false;
      },
    });
  }

  atualizar(entrega: Entrega, acao: 'reservar' | 'retirar' | 'concluir') {
    if (this.enviando) return;
    this.enviando = true;
    this.erroAcao = '';
    this.http.post(environment.apiUrl + '/entregas/' + entrega.numero + '/' + acao, {}).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => { this.enviando = false; this.carregar(this.pagina); },
      error: resposta => {
        this.enviando = false;
        if (resposta.status === 409) this.carregar(this.pagina);
        this.erroAcao = resposta.error?.mensagem ?? 'Não foi possível atualizar. Atualize a lista e tente de novo.';
      },
    });
  }

  rota(endereco: Endereco) {
    const destino = [endereco.rua, endereco.numero, endereco.bairro, endereco.cidade, endereco.estado, endereco.cep, 'Brasil']
      .filter(Boolean).join(', ');
    return 'https://www.google.com/maps/dir/?api=1&destination=' + encodeURIComponent(destino);
  }
}
