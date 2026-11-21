import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';

import { Ping, PingService } from '../ping/ping.service';

/** Bandeau indiquant si le backend est joignable. */
@Component({
  selector: 'app-statut-backend',
  imports: [DatePipe],
  template: `
    @if (injoignable()) {
      <p class="ko">❌ Backend injoignable : vérifie qu’il tourne sur le port 8080.</p>
    } @else if (ping(); as p) {
      <p class="ok">✅ {{ p.message }} ({{ p.timestamp | date: 'HH:mm:ss' }})</p>
    } @else {
      <p>Connexion au backend…</p>
    }
  `,
  styles: `
    p { padding: 0.75rem 1rem; border-radius: 6px; background: #f2f2f2; }
    .ok { background: #e6f4ea; }
    .ko { background: #fde8e8; }
  `,
})
export class StatutBackend implements OnInit {
  private readonly service = inject(PingService);

  protected readonly ping = signal<Ping | null>(null);
  protected readonly injoignable = signal(false);

  ngOnInit(): void {
    this.service.ping().subscribe({
      next: (p) => this.ping.set(p),
      error: () => this.injoignable.set(true),
    });
  }
}
