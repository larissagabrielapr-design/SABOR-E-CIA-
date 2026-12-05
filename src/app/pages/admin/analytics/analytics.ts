import { ChangeDetectionStrategy, Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { SidebarComponent } from '../../../shared/sidebar/sidebar';

import { RelatorioComponent } from '../dashboard/relatorio';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-analytics',
  standalone: true,
  imports: [CommonModule, SidebarComponent, RelatorioComponent],
  templateUrl: './analytics.html',
  styleUrl: './analytics.css'
})
export class AnalyticsComponent {}
