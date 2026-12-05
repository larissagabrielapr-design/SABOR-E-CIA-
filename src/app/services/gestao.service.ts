import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { expand, map, reduce } from 'rxjs';
import { environment } from '../../environments/environment';

export interface Pagina<T> {
  content: T[];
  page: { number: number; totalPages: number; totalElements: number };
}

@Injectable({ providedIn: 'root' })
export class GestaoService {
  private readonly base = environment.apiUrl + '/admin/';
  constructor(private http: HttpClient) {}

  pagina<T>(caminho: string, page = 0, size = 24, filtros: Record<string, string> = {}) {
    return this.http.get<Pagina<T>>(this.base + caminho, { params: { page, size, ...filtros } });
  }

  todos<T>(caminho: string) {
    return this.pagina<T>(caminho, 0, 50).pipe(
      expand(p => p.page.number + 1 < p.page.totalPages ? this.pagina<T>(caminho, p.page.number + 1, 50) : []),
      map(p => p.content),
      reduce((todos, parte) => todos.concat(parte), [] as T[]),
    );
  }

  get<T>(caminho: string) { return this.http.get<T>(this.base + caminho); }
  criar<T>(caminho: string, dados: object) { return this.http.post<T>(this.base + caminho, dados); }
  editar<T>(caminho: string, dados: object) { return this.http.put<T>(this.base + caminho, dados); }
  remover(caminho: string) { return this.http.delete<void>(this.base + caminho); }
}
