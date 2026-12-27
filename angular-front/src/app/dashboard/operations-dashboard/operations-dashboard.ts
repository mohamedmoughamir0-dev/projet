import { AfterViewInit, Component, ElementRef, OnDestroy, ViewChild, inject, signal } from '@angular/core';
import { DecimalPipe, DatePipe } from '@angular/common';
import { Subscription } from 'rxjs';
import { SmoothieChart, TimeSeries } from 'smoothie';
import { GATEWAY_URL } from '../../config';
import { AnalyticsSnapshot } from '../../model/operation.model';
import { SseService } from '../../services/sse';
import { EbankService } from '../../services/ebank';

/**
 * Tableau de bord temps réel des opérations : les statistiques calculées par Kafka Streams
 * arrivent chaque seconde (SSE) et sont affichées avec SmoothieChart, comme dans le TP Kafka.
 */
@Component({
  selector: 'app-operations-dashboard',
  imports: [DecimalPipe, DatePipe],
  templateUrl: './operations-dashboard.html',
})
export class OperationsDashboard implements AfterViewInit, OnDestroy {
  @ViewChild('chart') chartCanvas!: ElementRef<HTMLCanvasElement>;

  private sse = inject(SseService);
  private ebank = inject(EbankService);
  private subscription?: Subscription;
  private chart = new SmoothieChart({
    tooltip: true, minValue: 0, millisPerPixel: 50,
    grid: { fillStyle: '#ffffff', strokeStyle: '#eef1f6', verticalSections: 4, borderVisible: false },
    labels: { fillStyle: '#6b7486', fontSize: 11 },
  });
  private debitSeries = new TimeSeries();
  private creditSeries = new TimeSeries();

  snapshot = signal<AnalyticsSnapshot | null>(null);
  connected = signal(false);
  error = signal('');
  simulationRunning = signal(false);

  ngAfterViewInit(): void {
    this.chart.addTimeSeries(this.debitSeries, { strokeStyle: 'rgba(214, 69, 69, 1)', fillStyle: 'rgba(214, 69, 69, 0.12)', lineWidth: 2 });
    this.chart.addTimeSeries(this.creditSeries, { strokeStyle: 'rgba(15, 159, 116, 1)', fillStyle: 'rgba(15, 159, 116, 0.12)', lineWidth: 2 });
    this.chart.streamTo(this.chartCanvas.nativeElement, 1000);
    this.connect();
    this.ebank.simulationStatus().subscribe({ next: (s) => this.simulationRunning.set(s.running), error: () => {} });
  }

  connect(): void {
    this.subscription?.unsubscribe();
    this.error.set('');
    this.subscription = this.sse.stream<AnalyticsSnapshot>(`${GATEWAY_URL}/ANALYTICS-SERVICE/analytics`).subscribe({
      next: (s) => {
        this.connected.set(true);
        this.snapshot.set(s);
        this.debitSeries.append(s.timestamp, s.totalDebit);
        this.creditSeries.append(s.timestamp, s.totalCredit);
      },
      error: (e) => {
        this.connected.set(false);
        this.error.set('Flux interrompu (' + (e?.message ?? e) + '). Vérifiez Kafka et analytics-service.');
      },
      complete: () => this.connected.set(false),
    });
  }

  toggleSimulation(): void {
    this.ebank.setSimulation(!this.simulationRunning()).subscribe({
      next: (s) => this.simulationRunning.set(s.running),
      error: (e) => this.error.set(e?.error?.message || e?.message),
    });
  }

  ngOnDestroy(): void {
    this.subscription?.unsubscribe();
    this.chart.stop();
  }
}
