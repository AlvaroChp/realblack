import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { toSignal } from '@angular/core/rxjs-interop';

@Component({
  imports: [RouterLink],
  selector: 'app-artistas',
  templateUrl: './artistas.html',
  styles: `
    .artist-photo {
      width: min(100%, 160px);
      height: auto;
      aspect-ratio: 1;
      object-fit: cover;
    }
  `,
})
export class Artistas {
  artists = toSignal(inject(ApiService).getArtists(), { initialValue: [] });
}
