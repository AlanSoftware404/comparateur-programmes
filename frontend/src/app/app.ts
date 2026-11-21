import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';

import { ApiService } from './candidats/api.service';
import { Candidat, Ping } from './candidats/candidat';

@Component({
  selector: 'app-root',
  imports: [DatePipe],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App implements OnInit {
  private readonly api = inject(ApiService);

  protected readonly ping = signal<Ping | null>(null);
  protected readonly candidats = signal<Candidat[]>([]);
  protected readonly erreur = signal<string | null>(null);

  ngOnInit(): void {
    this.api.ping().subscribe({
      next: (p) => this.ping.set(p),
      error: () => this.erreur.set('Backend injoignable : vérifie qu’il tourne sur le port 8080.'),
    });
    this.api.candidats().subscribe({
      next: (c) => this.candidats.set(c),
      error: () => this.erreur.set('Backend injoignable : vérifie qu’il tourne sur le port 8080.'),
    });
  }
}
