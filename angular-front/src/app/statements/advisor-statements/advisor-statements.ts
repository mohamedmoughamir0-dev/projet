import { Component, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { StatementService } from '../../services/statement';
import { JobResult, Statement } from '../../model/statement.model';
import { errorMessage } from '../../model/credit.model';
import { LoadingService } from '../../services/loading';

/** Conseiller : lancement du job Spring Batch pour un mois et contrôle des relevés générés. */
@Component({
  selector: 'app-advisor-statements',
  imports: [FormsModule, DecimalPipe],
  templateUrl: './advisor-statements.html',
})
export class AdvisorStatements {
  public statementService = inject(StatementService);
  public loadingService = inject(LoadingService);

  month = this.previousMonth();
  statements = signal<Statement[]>([]);
  lastRun = signal<JobResult | null>(null);
  error = signal('');

  constructor() {
    this.load();
  }

  load(): void {
    this.error.set('');
    this.statementService.all(this.month).subscribe({
      next: (s) => this.statements.set(s),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  run(): void {
    this.error.set('');
    this.statementService.generate(this.month).subscribe({
      next: (r) => {
        this.lastRun.set(r);
        this.load();
      },
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  private previousMonth(): string {
    const d = new Date();
    d.setDate(1);
    d.setMonth(d.getMonth() - 1);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
  }
}
