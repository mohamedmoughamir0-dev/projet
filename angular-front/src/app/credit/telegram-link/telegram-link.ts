import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { CreditService } from '../../services/credit';
import { errorMessage, LinkCode, LinkStatus } from '../../model/credit.model';

@Component({
  selector: 'app-telegram-link',
  imports: [DatePipe],
  templateUrl: './telegram-link.html',
})
export class TelegramLinkPage {
  private creditService = inject(CreditService);

  status = signal<LinkStatus | null>(null);
  code = signal<LinkCode | null>(null);
  error = signal('');

  constructor() {
    this.refresh();
  }

  refresh(): void {
    this.error.set('');
    this.creditService.telegramStatus().subscribe({
      next: (s) => {
        this.status.set(s);
        if (s.linked) this.code.set(null);
      },
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  generate(): void {
    this.error.set('');
    this.creditService.generateLinkCode().subscribe({
      next: (c) => this.code.set(c),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  unlink(): void {
    this.creditService.unlinkTelegram().subscribe({
      next: () => this.refresh(),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
