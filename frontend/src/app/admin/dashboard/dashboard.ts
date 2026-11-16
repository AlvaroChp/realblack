import { Component, DestroyRef, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { ApiService } from '../../core/api.service';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, interval } from 'rxjs';
import { Appointment } from '../../core/models';
import { CitationRequest } from '../../core/models';

@Component({
  imports: [RouterLink],
  selector: 'app-dashboard',
  templateUrl: './dashboard.html',
})
export class Dashboard {
  auth = inject(AuthService);
  private api = inject(ApiService);

  requests = signal<CitationRequest[]>([]);
  appointments = signal<Appointment[]>([]);
  loadError = signal('');
  loading = signal(false);
  private destroyRef = inject(DestroyRef);

  constructor() {
    this.load();
    interval(30000).pipe(takeUntilDestroyed()).subscribe(() => this.load());
  }
  load() {
    if (this.loading()) return;
    this.loading.set(true); this.loadError.set('');
    forkJoin({ requests: this.api.getRequests(), appointments: this.api.getAppointments() })
      .pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
        next: result => {
          this.requests.set(result.requests); this.appointments.set(result.appointments); this.loading.set(false);
        },
        error: () => {
          this.loading.set(false);
          this.loadError.set('No se ha podido cargar el resumen. Comprueba la conexión con el backend y vuelve a iniciar sesión si ha caducado.');
        }
      });
  }
}
