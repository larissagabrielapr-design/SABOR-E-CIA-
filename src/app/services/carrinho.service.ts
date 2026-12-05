import { Injectable } from '@angular/core';

export interface ItemCarrinho {
  id: number;
  nome: string;
  preco: number;
  foto: string;
  quantidade: number;
  ingredientes: string[];
  removidos: string[];
  observacao: string;
}

export interface LinhaCarrinho extends ItemCarrinho {
  chave: string;
}

@Injectable({ providedIn: 'root' })
export class CarrinhoService {
  private itens: LinhaCarrinho[] = [];

  getItens() { return this.itens; }

  adicionar(item: ItemCarrinho) {
    if (!Number.isSafeInteger(item.quantidade) || item.quantidade < 1) return;
    const chave = JSON.stringify([item.id, [...new Set(item.removidos)].sort(), item.observacao.trim()]);
    const existe = this.itens.find(linha => linha.chave === chave);
    if (existe) {
      existe.quantidade += item.quantidade;
    } else {
      this.itens.push({ ...item, chave, removidos: [...item.removidos], observacao: item.observacao.trim() });
    }
  }

  remover(chave: string) {
    this.itens = this.itens.filter(item => item.chave !== chave);
  }

  aumentar(chave: string) {
    const item = this.itens.find(linha => linha.chave === chave);
    if (item) item.quantidade++;
  }

  diminuir(chave: string) {
    const item = this.itens.find(linha => linha.chave === chave);
    if (!item) return;
    item.quantidade--;
    if (item.quantidade === 0) this.remover(chave);
  }

  total() {
    const centavos = this.itens.reduce((total, item) => total + Math.round(item.preco * 100) * item.quantidade, 0);
    return (centavos / 100).toFixed(2);
  }

  quantidade() {
    return this.itens.reduce((total, item) => total + item.quantidade, 0);
  }

  limpar() { this.itens = []; }
}
