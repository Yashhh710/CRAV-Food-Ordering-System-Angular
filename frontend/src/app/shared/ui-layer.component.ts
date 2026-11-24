import { Component, ViewEncapsulation, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { UiState } from '../core/ui-state.service';
import { CheckoutService } from '../core/checkout.service';
import { money } from '../core/cart.service';
import { BtnIconsComponent } from './btn-icons.component';

/** Global toast (`#cc-toast`), modal overlay (`#cc-overlay`) and "call failed" dialog – same markup/classes as before. */
@Component({
  selector: 'app-ui-layer',
  imports: [RouterLink, BtnIconsComponent],
  encapsulation: ViewEncapsulation.None,
  template: `
<div id="cc-toast" [class]="ui.toastShow() ? 'show' : ''">{{ ui.toastText() }}</div>

<div id="cc-overlay" [class]="ui.overlay() ? 'show' : ''">
@if (ui.overlay(); as o) {
  @switch (o.kind) {
    @case ('qr-generating') {
      <div class="cc-qr-card"><div class="cc-spinner mb-3"></div><h4>Generating Demo Payment QR...</h4><p class="lead">Creating unique session for {{ m(asAny(o).total) }}...</p></div>
    }
    @case ('qr') {
      <div class="cc-qr-card">
        <span class="cc-qr-pill"><i class="fa-solid fa-graduation-cap"></i> Academic Demo Simulation</span>
        <h4 class="mb-1" style="color:#D90019; font-weight:700;">Scan to Pay</h4>
        <p class="lead mb-2" style="font-size:15px;">Order <b>#{{ asAny(o).data.orderId }}</b> &bull; <span style="color:#D90019; font-weight:700;">{{ m(asAny(o).data.total) }}</span></p>
        <div class="cc-qr-img-box"><img [src]="asAny(o).data.qrCodeDataUrl" alt="CRAV Demo Payment QR"></div>
        <div class="d-block"><div class="cc-qr-status" id="qr-live-status"><div class="pulse-dot"></div> Waiting for mobile payment...</div></div>
        <p class="cc-qr-instructions">Scan using <b>Google Lens</b> or your phone camera to open the mobile CRAV checkout.</p>
        <div class="mb-3"><a [href]="asAny(o).data.mobilePayUrl" target="_blank" class="cc-qr-test-btn"><i class="fa-solid fa-arrow-up-right-from-square"></i> Open Mobile Payment Page on this device</a></div>
        <button type="button" class="btn btn-sm btn-outline-secondary" id="cancel-qr-btn" (click)="checkout.cancelQr()">Cancel</button>
      </div>
    }
    @case ('qr-success') {
      <div class="cc-qr-card cc-success-card">
        <div class="cc-tick" style="background:#22c55e; color:#fff; width:64px; height:64px; border-radius:50%; display:inline-flex; align-items:center; justify-content:center; font-size:32px; margin-bottom:16px;"><i class="fa-solid fa-check"></i></div>
        <h3 style="color:#22c55e; font-weight:700;" class="mb-2">Demo Payment Successful!</h3>
        <p class="lead mb-2">Order <b>#{{ asAny(o).orderId }}</b> &bull; {{ m(asAny(o).total) }}</p>
        <p class="lead mb-3" style="font-size:13px; color:#64748b;">Transaction: <code>{{ asAny(o).txnId }}</code></p>
        <p class="lead mb-4" style="color:#22c55e; font-weight:600;"><i class="fa-solid fa-circle-check"></i> Synchronized with mobile payment!</p>
        <a routerLink="/order-tracking.html" [queryParams]="{order: asAny(o).orderId}" class="cus-btn primary w-100" (click)="ui.closeOverlay()"><app-btn-icons />Track Order Live</a>
      </div>
    }
    @case ('processing') {
      <div class="cc-modal"><div class="cc-spinner"></div><h4>Processing payment…</h4><p class="lead">Please don’t close or refresh this page.</p></div>
    }
    @case ('placing') {
      <div class="cc-modal"><div class="cc-spinner"></div><h4>Placing your order…</h4></div>
    }
    @case ('success') {
      <div class="cc-modal">
        <div class="cc-tick"><i class="fa-solid fa-check"></i></div>
        <h4>{{ asAny(o).order.payment.status === 'Paid' ? 'Payment successful!' : 'Order placed!' }}</h4>
        <p class="lead mb-8">Order <b>#{{ asAny(o).order.id }}</b> • {{ m(asAny(o).order.total) }}</p>
        <p class="lead mb-24">Your order is confirmed and a delivery partner has been assigned.</p>
        <a routerLink="/order-tracking.html" [queryParams]="{order: asAny(o).order.id}" class="cus-btn primary w-100" (click)="ui.closeOverlay()"><app-btn-icons />Track Order</a>
      </div>
    }
    @case ('reservation-ticket') {
      <div class="cc-qr-card text-center" style="max-width:460px; padding:32px 24px;">
        <h3 style="color:#D90019; margin-bottom:4px; letter-spacing:2px; font-weight:800;">CRAV</h3>
        <p style="color:#F5B900; font-size:13px; font-weight:700; margin-bottom:14px; text-transform:uppercase;">Official Table Reservation Ticket</p>
        <div style="background:#22c55e18; color:#22c55e; border:1px solid #22c55e; border-radius:20px; font-size:12px; font-weight:bold; padding:4px 14px; display:inline-block; margin-bottom:16px;"><i class="fa-solid fa-circle-check"></i> RESERVATION CONFIRMED</div>
        <div style="background:#D90019; color:#fff; font-size:26px; font-weight:bold; padding:12px; border-radius:12px; margin-bottom:18px;">Table {{ asAny(o).r.tableNumber }}</div>
        <div style="text-align:left; font-size:14px; margin-bottom:18px; border-bottom:1px dashed #e2e8f0; padding-bottom:14px; line-height:1.8;">
          <div class="d-flex justify-content-between"><span>Booking ID:</span><b>{{ asAny(o).r.bookingId }}</b></div>
          <div class="d-flex justify-content-between"><span>Guest Name:</span><b>{{ asAny(o).r.guestName }}</b></div>
          <div class="d-flex justify-content-between"><span>Party Size:</span><b>{{ asAny(o).r.guests }} Persons</b></div>
          <div class="d-flex justify-content-between"><span>Date &amp; Time:</span><b>{{ asAny(o).r.date }} &#64; {{ asAny(o).r.time }}</b></div>
          <div class="d-flex justify-content-between"><span>Contact:</span><b>{{ asAny(o).r.phone }}</b></div>
        </div>
        @if (asAny(o).r.qrCodeDataUrl) { <img [src]="asAny(o).r.qrCodeDataUrl" alt="QR Verification" style="width:160px; height:160px; margin:0 auto 16px; border:1px solid #eee; border-radius:8px; display:block;"> }
        <p class="text-muted mb-20" style="font-size:12px;">Scan QR to verify reservation status live</p>
        <div class="d-flex gap-2 justify-content-center flex-wrap">
          <button type="button" class="btn btn-dark btn-sm" (click)="print()"><i class="fa-solid fa-print me-1"></i> Print / Download</button>
          <a routerLink="/dashboard.html" class="btn btn-outline-danger btn-sm" (click)="ui.closeOverlay()">View My Reservations</a>
          <button type="button" class="btn btn-secondary btn-sm" (click)="ui.closeOverlay()">Close</button>
        </div>
      </div>
    }
    @case ('digital-ticket') {
      <div class="ticket-modal-card">
        <h3 style="color:#D90019; margin-bottom:4px; letter-spacing:2px;">CRAV</h3>
        <p style="color:#F5B900; font-size:13px; font-weight:600; margin-bottom:16px;">DIGITAL RESERVATION TICKET</p>
        <div style="background:#22c55e18; color:#22c55e; border:1px solid #22c55e; border-radius:20px; font-size:12px; font-weight:bold; padding:4px 12px; display:inline-block; margin-bottom:16px;">CONFIRMED RESERVATION</div>
        <div style="background:#D90019; color:#fff; font-size:24px; font-weight:bold; padding:10px; border-radius:10px; margin-bottom:18px;">Table {{ asAny(o).r.tableNumber }}</div>
        <div style="text-align:left; font-size:14px; margin-bottom:16px; border-bottom:1px dashed #eee; padding-bottom:12px;">
          <div class="d-flex justify-content-between mb-2"><span>Booking ID:</span><b>{{ asAny(o).r.bookingId }}</b></div>
          <div class="d-flex justify-content-between mb-2"><span>Guest Name:</span><b>{{ asAny(o).r.guestName }}</b></div>
          <div class="d-flex justify-content-between mb-2"><span>Guests:</span><b>{{ asAny(o).r.guests }} Persons</b></div>
          <div class="d-flex justify-content-between mb-2"><span>Date &amp; Time:</span><b>{{ asAny(o).r.date }} &#64; {{ asAny(o).r.time }}</b></div>
          @if (asAny(o).r.phone) { <div class="d-flex justify-content-between"><span>Phone:</span><b>{{ asAny(o).r.phone }}</b></div> }
        </div>
        @if (asAny(o).r.qrCodeDataUrl) { <img [src]="asAny(o).r.qrCodeDataUrl" style="width:160px; height:160px; margin-bottom:16px; border:1px solid #eee; border-radius:8px;"> }
        <div class="d-flex gap-2 justify-content-center">
          <button type="button" class="btn btn-outline-dark btn-sm" (click)="print()"><i class="fa-solid fa-print"></i> Print Ticket</button>
          <button type="button" class="btn btn-secondary btn-sm" (click)="ui.closeOverlay()">Close</button>
        </div>
      </div>
    }
  }
}
</div>

@if (ui.callError() !== null) {
  <div id="cc-mobile-error-overlay" class="cc-mobile-error-overlay show" role="dialog" aria-modal="true" (click)="onBackdrop($event)">
    <div class="cc-mobile-error-card">
      <button type="button" class="cc-modal-close-x" (click)="closeCall()" aria-label="Close">&times;</button>
      <div class="cc-mobile-error-icon"><i class="fa-solid fa-phone-slash"></i></div>
      <h4>Call Failed</h4>
      <p class="lead mb-16" style="font-size: 14px; color: #555;">Mobile Network Error: Cellular call forwarding unavailable. Could not connect to {{ ui.callError() }} via masked VoIP relay.</p>
      <div class="cc-mobile-error-details mb-20">
        <div><span>Error Code:</span> <b>NET_ERR_CELLULAR_UNAVAILABLE</b></div>
        <div><span>Carrier:</span> <b>VoIP Relay Timed Out (503)</b></div>
      </div>
      <button type="button" class="cc-mobile-error-btn" id="cc-dismiss-btn" (click)="closeCall()">Dismiss</button>
    </div>
  </div>
}`,
  host: { '(document:keydown.escape)': 'closeCall()' }
})
export class UiLayerComponent {
  readonly ui = inject(UiState);
  readonly checkout = inject(CheckoutService);
  m = money;
  asAny(o: unknown): any { return o; }
  print() { window.print(); }
  closeCall() { this.ui.callError.set(null); }
  onBackdrop(e: Event) { if (e.target === e.currentTarget) this.closeCall(); }
}
