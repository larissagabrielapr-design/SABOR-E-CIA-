import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, timeout } from 'rxjs';

interface CepResposta { erro?: boolean | string; logradouro?: string; bairro?: string; localidade?: string; uf?: string; }

@Injectable({ providedIn: 'root' })
export class CepService {
  private http = inject(HttpClient);

  buscar(cep: string) {
    return this.http.get<CepResposta>('https://viacep.com.br/ws/' + cep + '/json/').pipe(
      timeout(7000),
      map(dados => {
        if (dados.erro === true || dados.erro === 'true') return null;
        return { rua: dados.logradouro ?? '', bairro: dados.bairro ?? '',
          cidade: dados.localidade ?? '', estado: dados.uf ?? '' };
      }),
    );
  }
}
