import { CurrencyPipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, inject, OnInit } from '@angular/core';
import { environment } from '../../../environments/environment';
import { AuthService, Endereco } from '../../services/auth.service';

interface Entrega {
  numero: number;
  status: 'PRONTO' | 'SAIU_ENTREGA';
  minha: boolean;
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
  auth = inject(AuthService);
  entregas: Entrega[] = [];
  pagina = 0;
  totalPaginas = 0;
  carregando = false;
  enviando = false;
  erro = '';

  ngOnInit() { this.carregar(0); }

  carregar(pagina: number) {
    this.carregando = true;
    this.erro = '';
    this.http.get<PaginaEntregas>(environment.apiUrl + '/entregas', { params: { page: pagina } }).subscribe({
      next: resposta => {
        this.entregas = resposta.content;
        this.pagina = resposta.page.number;
        this.totalPaginas = resposta.page.totalPages;
        this.carregando = false;
        if (!this.entregas.length && this.pagina > 0) this.carregar(this.pagina - 1);
      },
      error: () => {
        this.erro = 'Não foi possível consultar as entregas.';
        this.carregando = false;
      },
    });
  }

  atualizar(entrega: Entrega, acao: 'retirar' | 'concluir') {
    if (this.enviando) return;
    this.enviando = true;
    this.erro = '';
    this.http.post(environment.apiUrl + '/entregas/' + entrega.numero + '/' + acao, {}).subscribe({
      next: () => { this.enviando = false; this.carregar(this.pagina); },
      error: resposta => {
        this.enviando = false;
        this.erro = resposta.error?.mensagem ?? 'Não foi possível atualizar. Atualize a lista e tente de novo.';
      },
    });
  }

  rota(endereco: Endereco) {
    const destino = [endereco.rua, endereco.numero, endereco.bairro, endereco.cidade, endereco.estado, endereco.cep, 'Brasil']
      .filter(Boolean).join(', ');
    return 'https://www.google.com/maps/dir/?api=1&destination=' + encodeURIComponent(destino);
  }
}
