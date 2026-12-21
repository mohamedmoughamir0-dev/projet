import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CreditService } from '../../services/credit';
import { CreditRequest, CreditStatus, errorMessage, STATUS_BADGES, STATUS_LABELS } from '../../model/credit.model';
import { LoadingService } from '../../services/loading';

@Component({
  selector: 'app-advisor-requests',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './advisor-requests.html',
})
export class AdvisorRequests {
  private creditService = inject(CreditService);
  public loadingService = inject(LoadingService);
  protected readonly labels = STATUS_LABELS;
  protected readonly badges = STATUS_BADGES;

  statusFilter: CreditStatus | '' = '';
  from = '';
  to = '';
  reasons: Record<string, string> = {};

  requests = signal<CreditRequest[]>([]);
  error = signal('');
  info = signal('');

  constructor() {
    this.load();
  }

  load(): void {
    this.error.set('');
    this.creditService.allRequests(this.statusFilter, this.from, this.to).subscribe({
      next: (r) => this.requests.set(r),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  resetFilters(): void {
    this.statusFilter = '';
    this.from = '';
    this.to = '';
    this.load();
  }

  decide(request: CreditRequest, decision: 'ACCEPTEE' | 'REFUSEE'): void {
    const reason = (this.reasons[request.reference] ?? '').trim();
    this.error.set('');
    this.info.set('');
    if (!reason) {
      this.error.set(`Indiquez un motif pour la demande ${request.reference}.`);
      return;
    }
    this.creditService.decide(request.reference, decision, reason).subscribe({
      next: (updated) => {
        this.info.set(`Demande ${updated.reference} : ${this.labels[updated.status]}.`);
        delete this.reasons[request.reference];
        this.load();
      },
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
