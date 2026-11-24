import { Injectable, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { ApiService } from './api.service';
import { AuthService } from './auth.service';
import { CartService, money } from './cart.service';
import { UiState } from './ui-state.service';

/** Order placement + demo QR payment flow (port of submitOrder / QR overlay logic in crav_cart.js). */
@Injectable({ providedIn: 'root' })
export class CheckoutService {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly cartSvc = inject(CartService);
  private readonly ui = inject(UiState);
  private readonly router = inject(Router);

  readonly payMethod = signal<'qr' | 'upi' | 'card' | 'cod'>('qr');
  /** set once an order has been placed so the empty-cart state is not shown on the checkout page */
  readonly done = signal(false);
  private pollTimer: any = null;

  private snapshotItems(t: any) {
    return t.cart.map((c: any) => ({ id: c.id, name: c.name, price: c.price, qty: c.qty, img: c.img }));
  }

  /** Card / UPI / cash-on-delivery order. */
  async placeOrder(t: any, f: any, paymentLabel: string, paid: boolean) {
    this.ui.showOverlay({ kind: paid ? 'processing' : 'placing' });
    let order: any = {
      id: 'CRV' + String(Math.floor(100000 + Math.random() * 900000)),
      placedAt: Date.now(), items: this.snapshotItems(t),
      subtotal: t.subtotal, discount: t.discount, delivery: t.delivery, total: t.total, coupon: t.code,
      customer: f, payment: { method: paymentLabel, status: paid ? 'Paid' : 'Pay on delivery' }, deliveryBoy: null
    };
    order.deliveryBoy = await this.cartSvc.assignDeliveryBoy(order.id);
    try {
      const res = await this.api.post('/api/orders', order, this.auth.getToken());
      if (res && res.order) order = res.order;
    } catch (err) { console.warn('Server order sync notice:', err); }
    this.cartSvc.upsertOrderFirst(order);
    this.done.set(true);
    this.cartSvc.clearCart();
    this.ui.showOverlay({ kind: 'success', order });
  }

  /** Demo UPI QR payment. */
  async startQr(t: any, customer: any) {
    clearInterval(this.pollTimer);
    this.ui.showOverlay({ kind: 'qr-generating', total: t.total });
    const payload = { items: t.cart, subtotal: t.subtotal, discount: t.discount, delivery: t.delivery, total: t.total, coupon: t.code, customer };
    let data: any;
    try {
      const res = await this.api.post('/api/payments/create-demo-qr', payload, this.auth.getToken());
      if (!res.success) throw new Error(res.message || 'Could not generate QR');
      data = res;
    } catch (err) {
      console.error('Server QR creation failed, using client demo fallback:', err);
      const fallbackId = 'CRV-DEMO-' + Math.floor(100000 + Math.random() * 900000);
      const mobileUrl = window.location.origin + '/pay-mobile.html?orderId=' + fallbackId + '&amount=' + encodeURIComponent(t.total);
      data = { orderId: fallbackId, total: t.total, mobilePayUrl: mobileUrl,
        qrCodeDataUrl: 'https://api.qrserver.com/v1/create-qr-code/?size=260x260&data=' + encodeURIComponent(mobileUrl) };
    }
    this.ui.showOverlay({ kind: 'qr', data });
    this.pollTimer = setInterval(async () => {
      try {
        const st = await this.api.get('/api/payments/status/' + encodeURIComponent(data.orderId));
        if (st && st.status === 'Successful') {
          clearInterval(this.pollTimer);
          this.paymentSuccess(data.orderId, st.transactionId, data.total, t, customer);
        }
      } catch { /* keep polling */ }
    }, 1500);
  }

  cancelQr() { clearInterval(this.pollTimer); this.ui.closeOverlay(); }

  private async paymentSuccess(orderId: string, txnId: string, total: number, t: any, customer: any) {
    const order: any = {
      id: orderId, placedAt: Date.now(), items: this.snapshotItems(t),
      subtotal: t.subtotal, discount: t.discount, delivery: t.delivery, total, coupon: t.code, customer,
      payment: { method: 'CRAV Demo QR Payment', status: 'Paid', transactionId: txnId || 'TXN-DEMO-VERIFIED' },
      deliveryBoy: null
    };
    this.cartSvc.assignDeliveryBoy(order.id).then(boy => {
      order.deliveryBoy = boy;
      this.api.post('/api/orders', order, this.auth.getToken()).catch(() => {});
      this.cartSvc.upsertOrderFirst(order);
    });
    this.cartSvc.clearCart();
    this.done.set(true);
    this.ui.showOverlay({ kind: 'qr-success', orderId, txnId: txnId || 'TXN-DEMO-SUCCESS', total });
    setTimeout(() => {
      this.ui.closeOverlay();
      this.router.navigate(['/order-tracking.html'], { queryParams: { order: orderId } });
    }, 2600);
  }

  fmt(n: any) { return money(n); }
}
