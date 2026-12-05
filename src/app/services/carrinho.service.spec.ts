import { CarrinhoService, ItemCarrinho } from './carrinho.service';

describe('CarrinhoService', () => {
  it('mantém personalizações em linhas separadas e calcula o total por quantidade', () => {
    const carrinho = new CarrinhoService();
    const prato: ItemCarrinho = {
      id: 1, nome: 'Prato', preco: 10.25, foto: '', quantidade: 2,
      ingredientes: ['Alho'], removidos: [], observacao: '',
    };
    carrinho.adicionar(prato);
    carrinho.adicionar({ ...prato, quantidade: 1, removidos: ['Alho'], observacao: 'Sem sal' });
    expect(carrinho.getItens().length).toBe(2);
    expect(carrinho.total()).toBe('30.75');
    carrinho.remover(carrinho.getItens()[1].chave);
    expect(carrinho.quantidade()).toBe(2);
    expect(carrinho.total()).toBe('20.50');
  });
});
