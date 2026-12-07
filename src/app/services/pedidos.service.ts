import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';
import { Endereco } from './auth.service';

export const fluxo = ['RECEBIDO', 'CONFIRMADO', 'EM_PREPARO', 'PRONTO', 'SAIU_ENTREGA', 'FINALIZADO'] as const;
export type StatusPedido = typeof fluxo[number] | 'CANCELADO';

export const rotulos: Record<StatusPedido, string> = {
  RECEBIDO: 'Recebido', CONFIRMADO: 'Confirmado', EM_PREPARO: 'Em preparo',
  PRONTO: 'Pronto', SAIU_ENTREGA: 'Saiu para entrega', FINALIZADO: 'Entregue', CANCELADO: 'Cancelado',
};

export interface Pedido {
  numero: number;
  cliente: string;
  data: string;
  status: StatusPedido;
  total: number;
  pagamento: string;
  endereco: Endereco;
  canal: string;
  motivoCancelamento: string | null;
  itens: { pratoId: number; nome: string; quantidade: number; preco: number; observacoes: string }[];
  timeline: { status: StatusPedido; data: string }[];
}

interface Pagina<T> {
  content: T[];
  page: { number: number; totalPages: number; totalElements: number };
}

@Injectable({ providedIn: 'root' })
export class PedidosService {
  private readonly base = environment.apiUrl;
  constructor(private http: HttpClient) {}

  criar(dados: { endereco: Endereco; pagamento: string; cupom: string; itens: {
    pratoId: number; quantidade: number; observacoes: string;
  }[] }) {
    return this.http.post<Pedido>(this.base + '/pedidos', dados);
  }

  meus(page: number) {
    return this.http.get<Pagina<Pedido>>(this.base + '/pedidos/meus', { params: { page, size: 12 } });
  }

  status(id: number) {
    return this.http.get<Pedido>(this.base + '/pedidos/' + id + '/status');
  }

  cancelarMeu(id: number, motivo: string) {
    return this.http.patch<Pedido>(this.base + '/pedidos/' + id + '/cancelar', { motivo });
  }

  listar(page: number, filtros: Record<string, string> = {}) {
    return this.http.get<Pagina<Pedido>>(this.base + '/admin/pedidos', { params: { page, size: 12, ...filtros } });
  }

  mudar(id: number, status: StatusPedido) {
    return this.http.patch<Pedido>(this.base + '/admin/pedidos/' + id + '/status', { status });
  }

  cancelar(id: number, motivo: string) {
    return this.http.patch<Pedido>(this.base + '/admin/pedidos/' + id + '/cancelar', { motivo });
  }
}
