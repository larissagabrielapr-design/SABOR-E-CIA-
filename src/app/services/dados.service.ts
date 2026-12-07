import { Injectable } from '@angular/core';

export interface Prato {
  id: number;
  name: string;
  desc: string;
  preco: string;
  categoria: string;
  foto: string;
  destaque: boolean;
  promocao: number;
  ativo: boolean;
  ingredientes: string[];
}

export interface Promocao {
  id: number;
  nome: string;
  desconto: string;
  validade: string;
  ativa: boolean;
}

export interface Cupom {
  id: number;
  codigo: string;
  desconto: string;
  usos: string;
  ativo: boolean;
}

@Injectable({ providedIn: 'root' })
export class DadosService {

  private defaultPratos: Prato[] = [
    { id: 1, name: 'Picanha na Brasa', desc: 'Corte especial grelhado na brasa com farofa', preco: '98.00', categoria: 'Pratos', foto: 'https://images.unsplash.com/photo-1558030006-450675393462?w=400', destaque: true, promocao: 0, ativo: true, ingredientes: ['Picanha', 'Farofa', 'Vinagrete', 'Limão', 'Alho'] },
    { id: 2, name: 'Massa ao Funghi', desc: 'Massa fresca com cogumelos e azeite trufado', preco: '62.00', categoria: 'Pratos', foto: 'https://images.unsplash.com/photo-1621996346565-e3dbc646d9a9?w=400', destaque: false, promocao: 15, ativo: true, ingredientes: ['Massa fresca', 'Cogumelos', 'Azeite trufado', 'Parmesão', 'Alho'] },
    { id: 3, name: 'Lagosta Grelhada', desc: 'Lagosta fresca com manteiga de ervas', preco: '185.00', categoria: 'Pratos', foto: 'https://images.unsplash.com/photo-1565680018434-b513d5e5fd47?w=400', destaque: true, promocao: 0, ativo: true, ingredientes: ['Lagosta', 'Manteiga', 'Ervas finas', 'Limão siciliano'] },
    { id: 4, name: 'Salmão ao Molho', desc: 'Filé de salmão grelhado com molho de maracujá', preco: '89.00', categoria: 'Pratos', foto: 'https://images.unsplash.com/photo-1519708227418-c8fd9a32b7a2?w=400', destaque: false, promocao: 0, ativo: true, ingredientes: ['Salmão', 'Molho maracujá', 'Arroz', 'Brócolis'] },
    { id: 5, name: 'Tiramisù Clássico', desc: 'Receita italiana original com mascarpone', preco: '38.00', categoria: 'Sobremesas', foto: 'https://images.unsplash.com/photo-1571877227200-a0d98ea607e9?w=400', destaque: false, promocao: 25, ativo: true, ingredientes: ['Mascarpone', 'Café', 'Biscoito', 'Cacau', 'Ovos'] },
    { id: 6, name: 'Cheesecake de Frutas', desc: 'Base crocante com creme e frutas vermelhas', preco: '32.00', categoria: 'Sobremesas', foto: 'https://images.unsplash.com/photo-1533134242443-d4fd215305ad?w=400', destaque: false, promocao: 0, ativo: true, ingredientes: ['Cream cheese', 'Frutas vermelhas', 'Biscoito', 'Manteiga'] },
    { id: 7, name: 'Combo Drinks', desc: '2 drinques artesanais à escolha', preco: '40.60', categoria: 'Bebidas', foto: 'https://images.unsplash.com/photo-1551538827-9c037cb4f32a?w=400', destaque: false, promocao: 30, ativo: true, ingredientes: ['Gin', 'Tônica', 'Limão', 'Hortelã'] },
    { id: 8, name: 'Salada Caesar', desc: 'Frango grelhado, croutons e parmesão', preco: '42.00', categoria: 'Entradas', foto: 'https://images.unsplash.com/photo-1512852939750-1305098529bf?w=400', destaque: false, promocao: 0, ativo: true, ingredientes: ['Alface romana', 'Frango', 'Croutons', 'Parmesão', 'Molho caesar'] },
  ];

  private defaultPromocoes: Promocao[] = [
    { id: 1, nome: 'Happy Hour', desconto: '20', validade: '2026-07-01', ativa: true },
    { id: 2, nome: 'Segunda Feliz', desconto: '15', validade: '2026-06-30', ativa: true },
  ];

  private defaultCupons: Cupom[] = [
    { id: 1, codigo: 'SABOR10', desconto: '10', usos: '100', ativo: true },
    { id: 2, codigo: 'SABOR20', desconto: '20', usos: '50', ativo: true },
  ];

  getPratos(): Prato[] {
    const data = localStorage.getItem('pratos');
    return data ? JSON.parse(data) : this.defaultPratos;
  }

  savePratos(pratos: Prato[]) {
    localStorage.setItem('pratos', JSON.stringify(pratos));
  }

  getPromocoes(): Promocao[] {
    const data = localStorage.getItem('promocoes');
    return data ? JSON.parse(data) : this.defaultPromocoes;
  }

  savePromocoes(promocoes: Promocao[]) {
    localStorage.setItem('promocoes', JSON.stringify(promocoes));
  }

  getCupons(): Cupom[] {
    const data = localStorage.getItem('cupons');
    return data ? JSON.parse(data) : this.defaultCupons;
  }

  saveCupons(cupons: Cupom[]) {
    localStorage.setItem('cupons', JSON.stringify(cupons));
  }
}
