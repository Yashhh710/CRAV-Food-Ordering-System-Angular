import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';

/**
 * Thin wrapper over HttpClient that mirrors the behaviour of the original `fetch(...).then(r => r.json())`
 * calls: the JSON body is returned for any HTTP status (the API always answers `{ success, message, ... }`),
 * and the promise only rejects on network failures.
 */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  async call<T = any>(method: string, url: string, body?: unknown, token?: string | null): Promise<T> {
    let headers = new HttpHeaders();
    if (token) headers = headers.set('Authorization', 'Bearer ' + token);
    try {
      return await firstValueFrom(this.http.request<T>(method, url, { body, headers }));
    } catch (e) {
      if (e instanceof HttpErrorResponse && e.status > 0 && e.error && typeof e.error === 'object') {
        return e.error as T;
      }
      throw e;
    }
  }

  /** Same as `call` but also reports the HTTP status (used by the admin console). */
  async callWithStatus<T = any>(method: string, url: string, body?: unknown, token?: string | null):
    Promise<{ ok: boolean; status: number; data: T }> {
    let headers = new HttpHeaders({ Accept: 'application/json' });
    if (token) headers = headers.set('Authorization', 'Bearer ' + token);
    try {
      const res = await firstValueFrom(this.http.request<T>(method, url, { body, headers, observe: 'response' }));
      return { ok: true, status: res.status, data: (res.body ?? {}) as T };
    } catch (e) {
      if (e instanceof HttpErrorResponse && e.status > 0) {
        const data = (e.error && typeof e.error === 'object' ? e.error : {}) as T;
        return { ok: false, status: e.status, data };
      }
      throw e;
    }
  }

  get<T = any>(url: string, token?: string | null) { return this.call<T>('GET', url, undefined, token); }
  post<T = any>(url: string, body?: unknown, token?: string | null) { return this.call<T>('POST', url, body ?? {}, token); }
  put<T = any>(url: string, body?: unknown, token?: string | null) { return this.call<T>('PUT', url, body ?? {}, token); }
  delete<T = any>(url: string, token?: string | null) { return this.call<T>('DELETE', url, undefined, token); }
}
