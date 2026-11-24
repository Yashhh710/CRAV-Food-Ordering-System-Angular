import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { ApiService } from './api.service';

const TOKEN_KEY = 'crav_auth_token';
const REFRESH_KEY = 'crav_refresh_token';
const USER_KEY = 'crav_auth_user';
const REDIRECT_KEY = 'crav_redirect_after_auth';

export interface AuthUser { id?: string; firstName?: string; lastName?: string; email?: string; phone?: string; role?: string; isVerified?: boolean; }

/** Port of the original `CravAuth` helper (customer session: JWT + user kept in localStorage). */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  private readonly tokenSig = signal<string | null>(localStorage.getItem(TOKEN_KEY));
  private readonly userSig = signal<AuthUser | null>(this.readUser());

  readonly user = this.userSig.asReadonly();
  readonly loggedIn = computed(() => !!(this.tokenSig() && this.userSig()));
  /** Header user-icon state (was `updateHeaderUi`). */
  readonly accountLink = computed(() => (this.userSig() ? '/dashboard.html' : '/login.html'));
  readonly accountTitle = computed(() => {
    const u = this.userSig();
    return u ? 'My Account (' + (u.firstName || 'User') + ')' : 'Login / Signup';
  });
  readonly accountIcon = computed(() => (this.userSig() ? 'fa-solid fa-user-check' : 'fa-regular fa-user'));
  readonly accountIconColor = computed(() => (this.userSig() ? '#F5B900' : ''));

  private readUser(): AuthUser | null {
    try { const u = localStorage.getItem(USER_KEY); return u ? JSON.parse(u) : null; } catch { return null; }
  }
  getToken() { return localStorage.getItem(TOKEN_KEY); }
  getUser() { return this.readUser(); }
  isLoggedIn() { return !!(this.getToken() && this.getUser()); }

  setSession(token: string | null, refresh: string | null, user: AuthUser | null) {
    if (token) { localStorage.setItem(TOKEN_KEY, token); this.tokenSig.set(token); }
    if (refresh) localStorage.setItem(REFRESH_KEY, refresh);
    if (user) { localStorage.setItem(USER_KEY, JSON.stringify(user)); this.userSig.set(user); }
  }
  clearSession() {
    localStorage.removeItem(TOKEN_KEY); localStorage.removeItem(REFRESH_KEY); localStorage.removeItem(USER_KEY);
    this.tokenSig.set(null); this.userSig.set(null);
  }
  logout() { this.clearSession(); this.router.navigateByUrl('/index.html'); }

  setRedirect(url: string) { sessionStorage.setItem(REDIRECT_KEY, url); }
  getRedirect() { return sessionStorage.getItem(REDIRECT_KEY); }
  clearRedirect() { sessionStorage.removeItem(REDIRECT_KEY); }

  register(data: any) { return this.api.post('/api/auth/register', data); }
  resendOtp(email: string) { return this.api.post('/api/auth/resend-otp', { email }); }
  async verifyOtp(email: string, otp: string) {
    const res = await this.api.post('/api/auth/verify-otp', { email, otp });
    if (res.success && res.token && res.user) this.setSession(res.token, res.refreshToken, res.user);
    return res;
  }
  async login(email: string, password: string) {
    const res = await this.api.post('/api/auth/login', { email, password });
    if (res.success && res.token && res.user) this.setSession(res.token, res.refreshToken, res.user);
    return res;
  }
  fetchProfile() {
    const token = this.getToken();
    if (!token) return Promise.reject(new Error('No token'));
    return this.api.get('/api/user/profile', token);
  }
}
