import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CreditService } from '../../services/credit';
import { DashboardStats } from '../../model/operation.model';
import { errorMessage } from '../../model/credit.model';
import { LoadingService } from '../../services/loading';

@Component({
  selector: 'app-advisor-dashboard',
  imports: [FormsModule, RouterLink],
  templateUrl: './advisor-dashboard.html',
})
export class AdvisorDashboard {
  private creditService = inject(CreditService);
  public loadingService = inject(LoadingService);

  from = '';
  to = '';
  stats = signal<DashboardStats | null>(null);
  error = signal('');

  constructor() {
    this.load();
  }

  load(): void {
    this.error.set('');
    this.creditService.stats(this.from, this.to).subscribe({
      next: (s) => this.stats.set(s),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  reset(): void {
    this.from = '';
    this.to = '';
    this.load();
  }

  percent(value: number, total: number): number {
    return total ? (value * 100) / total : 0;
  }

  /** Délai moyen lisible : "2 j 3 h", "4 h 12 min", "35 min" ou "20 s". */
  formatDuration(seconds: number | null): string {
    if (seconds == null) return '—';
    const s = Math.round(seconds);
    const d = Math.floor(s / 86400), h = Math.floor((s % 86400) / 3600), m = Math.floor((s % 3600) / 60);
    if (d > 0) return `${d} j ${h} h`;
    if (h > 0) return `${h} h ${m} min`;
    if (m > 0) return `${m} min`;
    return `${s} s`;
  }
}
