import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { StatementService } from '../../services/statement';
import { Statement, StatementDetails } from '../../model/statement.model';
import { errorMessage } from '../../model/credit.model';
import { LoadingService } from '../../services/loading';

@Component({
  selector: 'app-my-statements',
  imports: [DatePipe, DecimalPipe],
  templateUrl: './my-statements.html',
})
export class MyStatements {
  public statementService = inject(StatementService);
  public loadingService = inject(LoadingService);

  statements = signal<Statement[]>([]);
  details = signal<StatementDetails | null>(null);
  error = signal('');

  constructor() {
    this.statementService.mine().subscribe({
      next: (s) => this.statements.set(s),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  open(statement: Statement): void {
    this.statementService.details(statement.id).subscribe({
      next: (d) => this.details.set(d),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
