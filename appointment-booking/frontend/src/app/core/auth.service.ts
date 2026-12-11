import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { Session } from './models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);
  session: Session | null = JSON.parse(sessionStorage.getItem('session') ?? 'null');

  login(email: string, password: string) {
    return this.http.post<Session>('/api/auth/login', { email, password }).pipe(tap(s => this.store(s)));
  }
  register(name: string, email: string, password: string) {
    return this.http.post<Session>('/api/auth/register', { name, email, password }).pipe(tap(s => this.store(s)));
  }
  logout() {
    this.session = null;
    sessionStorage.removeItem('session');
    this.router.navigate(['/login']);
  }
  private store(s: Session) {
    this.session = s;
    sessionStorage.setItem('session', JSON.stringify(s));
  }
}
