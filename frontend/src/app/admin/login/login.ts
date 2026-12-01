import { Component, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';

@Component({
  imports: [FormsModule],
  selector: 'app-login',
  templateUrl: './login.html',
})
export class Login {
  private auth = inject(AuthService);
  private router = inject(Router);

  username = '';
  password = '';
  error = signal('');
  message = signal('');
  busy = signal(false);
  recovering = signal(false);
  resetToken = new URLSearchParams(window.location.hash.slice(1)).get('reset') ?? '';
  newPassword = '';
  repeatPassword = '';
  constructor() {
    if (this.resetToken) window.history.replaceState(null, '', window.location.pathname + window.location.search);
  }
  recover() {
    this.error.set(''); this.message.set(''); this.busy.set(true);
    this.auth.requestPasswordReset(this.username).subscribe({
      next: result => { this.message.set(result.message); this.busy.set(false); },
      error: () => { this.error.set('No se ha podido solicitar el cambio. Inténtalo de nuevo.'); this.busy.set(false); }
    });
  }
  reset() {
    this.error.set(''); this.message.set('');
    if (this.newPassword !== this.repeatPassword) {
      this.error.set('Las contraseñas no coinciden.'); return;
    }
    this.busy.set(true);
    this.auth.confirmPasswordReset(this.resetToken, this.newPassword).subscribe({
      next: result => {
        this.message.set(result.message); this.resetToken = ''; this.password = '';
        this.newPassword = ''; this.repeatPassword = ''; this.busy.set(false);
      },
      error: () => {
        this.error.set('No se ha podido cambiar la contraseña. Usa entre 12 y 72 caracteres (máximo 72 bytes) o solicita otro enlace si ha caducado.');
        this.busy.set(false);
      }
    });
  }

  submit() {
    this.error.set('');
    this.auth.login(this.username, this.password).subscribe({
      next: () => this.router.navigate(['/admin']),
      error: (response: HttpErrorResponse) => {
        this.error.set(response.status === 401
          ? 'Usuario o contraseña incorrectos.'
          : 'No se ha podido iniciar sesión. Comprueba que el servidor esté disponible e inténtalo de nuevo.');
      }
    });
  }
}
