import { Injectable, signal } from '@angular/core';

/** Toast (`#cc-toast`) and modal overlay (`#cc-overlay`) state, rendered by <app-ui-layer> in the root component. */
export type OverlayState =
  | { kind: 'qr-generating'; total: number }
  | { kind: 'qr'; data: any }
  | { kind: 'qr-success'; orderId: string; txnId: string; total: number }
  | { kind: 'processing' | 'placing' }
  | { kind: 'success'; order: any }
  | { kind: 'reservation-ticket'; r: any }
  | { kind: 'digital-ticket'; r: any }
  | { kind: 'call-error'; name: string };

@Injectable({ providedIn: 'root' })
export class UiState {
  readonly toastText = signal('');
  readonly toastShow = signal(false);
  readonly overlay = signal<OverlayState | null>(null);
  /** true on pages whose original HTML loaded crav_cart.js (enables tel: interception etc.) */
  readonly callError = signal<string | null>(null);
  readonly cartRuntime = signal(false);
  private timer: any;

  toast(msg: string) {
    this.toastText.set(msg);
    this.toastShow.set(true);
    clearTimeout(this.timer);
    this.timer = setTimeout(() => this.toastShow.set(false), 2200);
  }
  showOverlay(o: OverlayState) { this.overlay.set(o); }
  closeOverlay() { this.overlay.set(null); }
}
