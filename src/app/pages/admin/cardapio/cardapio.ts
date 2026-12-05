import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize, forkJoin, Observable } from 'rxjs';
import { SidebarComponent } from '../../../shared/sidebar/sidebar';
import { GestaoCardapioComponent } from './gestao-cardapio';
import { GestaoService } from '../../../services/gestao.service';

interface Promocao { id: number; nome: string; desconto: number; validade: string; ativa: boolean; }
interface Cupom { id: number; codigo: string; desconto: number; usos: number; ativo: boolean; }

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-cardapio',
  standalone: true,
  imports: [CommonModule, FormsModule, SidebarComponent, GestaoCardapioComponent],
  templateUrl: './cardapio.html',
  styleUrl: './cardapio.css'
})
export class CardapioComponent implements OnInit {
  showPromoModal = false;
  showCupomModal = false;
  abaAtiva = 'pratos';
  salvoMsg = '';
  erro = '';
  ocupado = false;
  promocoes: Promocao[] = [];
  cupons: Cupom[] = [];
  novaPromo = { nome: '', desconto: 0, validade: '', ativa: true };
  novoCupom = { codigo: '', desconto: 0, usos: 1, ativo: true };

  constructor(private api: GestaoService) {}
  ngOnInit() { this.carregar(); }

  carregar() {
    forkJoin([this.api.todos<Promocao>('promocoes'), this.api.todos<Cupom>('cupons')]).subscribe({
      next: ([promocoes, cupons]) => { this.promocoes = promocoes; this.cupons = cupons; },
      error: () => this.erro = 'Não foi possível carregar promoções e cupons.',
    });
  }

  adicionarPromo() {
    this.salvar(this.api.criar('promocoes', this.novaPromo), () => {
      this.novaPromo = { nome: '', desconto: 0, validade: '', ativa: true };
      this.showPromoModal = false;
    });
  }

  togglePromo(p: Promocao) { this.salvar(this.api.editar('promocoes/' + p.id, { ativo: !p.ativa })); }
  removerPromo(p: Promocao) { if (confirm('Remover a promoção ' + p.nome + '?')) this.salvar(this.api.remover('promocoes/' + p.id)); }

  adicionarCupom() {
    this.salvar(this.api.criar('cupons', this.novoCupom), () => {
      this.novoCupom = { codigo: '', desconto: 0, usos: 1, ativo: true };
      this.showCupomModal = false;
    });
  }

  toggleCupom(c: Cupom) { this.salvar(this.api.editar('cupons/' + c.id, { ativo: !c.ativo })); }
  removerCupom(c: Cupom) { if (confirm('Remover o cupom ' + c.codigo + '?')) this.salvar(this.api.remover('cupons/' + c.id)); }

  private salvar(acao: Observable<unknown>, depois?: () => void) {
    if (this.ocupado) return;
    this.ocupado = true;
    this.erro = this.salvoMsg = '';
    acao.pipe(finalize(() => this.ocupado = false)).subscribe({
      next: () => { this.salvoMsg = 'Alteração salva.'; depois?.(); this.carregar(); },
      error: erro => this.erro = erro.error?.mensagem ?? 'Não foi possível salvar.',
    });
  }
}
