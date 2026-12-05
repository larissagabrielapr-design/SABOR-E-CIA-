import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { expand, map, reduce } from 'rxjs';
import { environment } from '../../environments/environment';

export interface PratoPublico {
  id: number;
  nome: string;
  desc: string;
  categoria: string;
  preco: number;
  foto: string;
  ingredientes: string[];
  avaliacao: number | null;
  minutos: number;
}

interface Pagina {
  content: PratoPublico[];
  page: { number: number; totalPages: number };
}

@Injectable({ providedIn: 'root' })
export class CardapioService {
  constructor(private http: HttpClient) {}

  getCardapio() {
    return this.pagina(0).pipe(
      expand(pagina => pagina.page.number + 1 < pagina.page.totalPages ? this.pagina(pagina.page.number + 1) : []),
      map(pagina => pagina.content),
      reduce((pratos, lote) => pratos.concat(lote), [] as PratoPublico[]),
    );
  }

  private pagina(page: number) {
    return this.http.get<Pagina>(environment.apiUrl + '/cardapio', { params: { page, size: 50 } });
  }
}
