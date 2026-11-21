import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { App } from './app';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
  });

  it('affiche les candidats renvoyés par le backend', async () => {
    const fixture = TestBed.createComponent(App);
    const http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();

    http.expectOne('/api/ping').flush({ message: 'Le backend répond', timestamp: new Date().toISOString() });
    http.expectOne('/api/candidats').flush([
      { id: 'x', nom: 'Candidat X', parti: 'Parti fictif', programmePublie: true },
    ]);
    await fixture.whenStable();

    const html = fixture.nativeElement as HTMLElement;
    expect(html.textContent).toContain('Le backend répond');
    expect(html.textContent).toContain('Candidat X');
    http.verify();
  });
});
