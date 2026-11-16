import { Component, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { ImageInput } from '../../core/image-input.component';

@Component({
  imports: [FormsModule, ImageInput],
  selector: 'app-solicitar-cita',
  templateUrl: './solicitar-cita.html',
})
export class SolicitarCita {
  private api = inject(ApiService);
  private router = inject(Router);

  artists = signal<{ id: number; name: string }[]>([]);

  model = {
    name: '',
    email: '',
    phone: '',
    artistId: '' as string,
    style: '',
    bodyPart: '',
    size: '',
    idea: '',
    observations: '',
    referenceImage: '',
    privacy: false
  };

  error = signal('');

  constructor() {
    this.api.getArtists().subscribe(a => this.artists.set(a));
  }

  send() {
    this.error.set('');
    const m = this.model;
    if (!m.name || !m.email || !m.phone || !m.style || !m.bodyPart || !m.size || !m.idea) {
      this.error.set('Completa todos los campos obligatorios.');
      return;
    }
    if (!m.privacy) {
      this.error.set('Debes aceptar la información de privacidad.');
      return;
    }
    const artistName = this.artists().find(a => a.id === +m.artistId)?.name ?? 'Sin preferencia';
    this.api
      .createRequest({
        name: m.name,
        email: m.email,
        phone: m.phone,
        artist: artistName,
        style: m.style,
        bodyPart: m.bodyPart,
        size: m.size,
        idea: m.idea,
        observations: m.observations,
        referenceImage: m.referenceImage
      })
      .subscribe({
        next: () => this.router.navigate(['/gracias']),
        error: (response: HttpErrorResponse) => {
          if (response.status === 0) {
            this.error.set('No se pudo conectar con el estudio. Comprueba tu conexión e inténtalo de nuevo.');
          } else if (response.status === 400 && typeof response.error?.error === 'string') {
            this.error.set(response.error.error);
          } else {
            this.error.set('No se pudo guardar la solicitud. Inténtalo de nuevo más tarde.');
          }
        }
      });
  }
}
