import { Component, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CreditService } from '../../services/credit';
import { CreditRequest, errorMessage } from '../../model/credit.model';
import { LoadingService } from '../../services/loading';

@Component({
  selector: 'app-credit-new',
  imports: [FormsModule, DecimalPipe, RouterLink],
  templateUrl: './credit-new.html',
})
export class CreditNew {
  private creditService = inject(CreditService);
  public loadingService = inject(LoadingService);

  amount: number | null = null;
  durationMonths: number | null = null;
  step = signal<'form' | 'recap' | 'done'>('form');
  error = signal<string>('');
  created = signal<CreditRequest | null>(null);

  review(): void {
    this.error.set('');
    if (!this.amount || this.amount < 1000 || this.amount > 2000000) {
      this.error.set('Le montant doit être compris entre 1 000 et 2 000 000 DH.');
      return;
    }
    if (!this.durationMonths || this.durationMonths < 6 || this.durationMonths > 360) {
      this.error.set('La durée doit être comprise entre 6 et 360 mois.');
      return;
    }
    this.step.set('recap');
  }

  confirm(): void {
    this.error.set('');
    this.creditService.create(this.amount!, this.durationMonths!).subscribe({
      next: (request) => {
        this.created.set(request);
        this.step.set('done');
      },
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  restart(): void {
    this.amount = null;
    this.durationMonths = null;
    this.created.set(null);
    this.step.set('form');
  }
}
