import { Component, ElementRef, AfterViewInit, OnDestroy, ViewEncapsulation, inject } from '@angular/core';
import { Router } from '@angular/router';
import { TemplatePage } from '../../core/page';
import { AuthService } from '../../core/auth.service';
import { CartService } from '../../core/cart.service';
import { UiState } from '../../core/ui-state.service';

declare const $: any;

@Component({
  selector: 'app-page-pay-mobile',
  imports: [],
  templateUrl: './pay-mobile.component.html',
  styles: ["\n    :root {\n      --crav-red: #D90019;\n      --crav-burgundy: #8F1420;\n      --crav-cream: #FFF9E9;\n      --crav-gold: #F5B900;\n      --crav-black: #080808;\n      --crav-white: #FFFFFF;\n    }\n    * { box-sizing: border-box; margin: 0; padding: 0; font-family: 'Poppins', sans-serif; }\n    body {\n      background: #0f0f11;\n      color: var(--crav-white);\n      min-height: 100vh;\n      display: flex;\n      flex-direction: column;\n      align-items: center;\n      justify-content: center;\n      padding: 16px;\n    }\n    .pay-card {\n      background: #18181c;\n      border: 1px solid rgba(255,255,255,0.08);\n      border-radius: 24px;\n      width: 100%;\n      max-width: 440px;\n      padding: 28px 24px;\n      box-shadow: 0 20px 50px rgba(0,0,0,0.6);\n      position: relative;\n      overflow: hidden;\n    }\n    .pay-card::before {\n      content: '';\n      position: absolute;\n      top: 0; left: 0; right: 0;\n      height: 6px;\n      background: linear-gradient(90deg, var(--crav-red), var(--crav-gold));\n    }\n    .demo-pill {\n      display: inline-block;\n      background: rgba(245, 185, 0, 0.15);\n      color: var(--crav-gold);\n      border: 1px solid rgba(245, 185, 0, 0.4);\n      padding: 4px 12px;\n      border-radius: 20px;\n      font-size: 11px;\n      font-weight: 700;\n      letter-spacing: 1px;\n      text-transform: uppercase;\n      margin-bottom: 16px;\n    }\n    .brand-header {\n      text-align: center;\n      margin-bottom: 24px;\n    }\n    .brand-logo {\n      height: 48px;\n      margin-bottom: 8px;\n    }\n    .order-meta-box {\n      background: rgba(255,255,255,0.04);\n      border-radius: 16px;\n      padding: 18px;\n      margin-bottom: 24px;\n      border: 1px dashed rgba(255,255,255,0.12);\n    }\n    .meta-row {\n      display: flex;\n      justify-content: space-between;\n      align-items: center;\n      margin-bottom: 10px;\n      font-size: 14px;\n    }\n    .meta-row:last-child { margin-bottom: 0; }\n    .meta-label { color: #a0a0a5; }\n    .meta-value { font-weight: 600; color: #fff; }\n    .amount-large {\n      font-size: 32px;\n      font-weight: 800;\n      color: var(--crav-red);\n      text-align: center;\n      margin: 16px 0;\n    }\n    .status-badge {\n      display: inline-flex;\n      align-items: center;\n      gap: 6px;\n      padding: 6px 14px;\n      border-radius: 20px;\n      font-size: 12px;\n      font-weight: 700;\n    }\n    .status-pending {\n      background: rgba(245, 185, 0, 0.15);\n      color: var(--crav-gold);\n    }\n    .status-success {\n      background: rgba(34, 197, 94, 0.15);\n      color: #22c55e;\n      border: 1px solid rgba(34, 197, 94, 0.4);\n    }\n    .btn-pay-now {\n      width: 100%;\n      background: var(--crav-red);\n      color: #fff;\n      border: none;\n      padding: 16px;\n      border-radius: 14px;\n      font-size: 18px;\n      font-weight: 700;\n      cursor: pointer;\n      display: flex;\n      align-items: center;\n      justify-content: center;\n      gap: 10px;\n      box-shadow: 0 8px 24px rgba(217, 0, 25, 0.4);\n      transition: all 0.2s ease;\n    }\n    .btn-pay-now:active {\n      transform: scale(0.98);\n      background: var(--crav-burgundy);\n    }\n    .btn-pay-now:disabled {\n      opacity: 0.6;\n      cursor: not-allowed;\n    }\n    .btn-track {\n      width: 100%;\n      background: #22c55e;\n      color: #fff;\n      text-decoration: none;\n      padding: 16px;\n      border-radius: 14px;\n      font-size: 16px;\n      font-weight: 700;\n      display: flex;\n      align-items: center;\n      justify-content: center;\n      gap: 8px;\n      margin-top: 14px;\n      box-shadow: 0 8px 24px rgba(34, 197, 94, 0.3);\n    }\n    .disclaimer {\n      font-size: 11px;\n      color: #71717a;\n      text-align: center;\n      margin-top: 20px;\n      line-height: 1.4;\n    }\n    /* Processing & Success states */\n    .view-state { display: none; }\n    .view-state.active { display: block; }\n    .spinner-ring {\n      width: 60px;\n      height: 60px;\n      border: 4px solid rgba(217, 0, 25, 0.2);\n      border-top-color: var(--crav-red);\n      border-radius: 50%;\n      animation: spin 1s linear infinite;\n      margin: 20px auto;\n    }\n    @keyframes spin { 100% { transform: rotate(360deg); } }\n    .success-check-circle {\n      width: 72px;\n      height: 72px;\n      border-radius: 50%;\n      background: rgba(34, 197, 94, 0.15);\n      border: 2px solid #22c55e;\n      color: #22c55e;\n      font-size: 36px;\n      display: flex;\n      align-items: center;\n      justify-content: center;\n      margin: 16px auto;\n      animation: popIn 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);\n    }\n    @keyframes popIn {\n      0% { transform: scale(0.5); opacity: 0; }\n      100% { transform: scale(1); opacity: 1; }\n    }\n  "],
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class PayMobileComponent {

  readonly auth = inject(AuthService);
  readonly cart = inject(CartService);
  readonly ui = inject(UiState);
  private readonly router = inject(Router);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private timers: any[] = [];

  ngAfterViewInit(): void {
    this.setup();
  }
  ngOnDestroy(): void {
    
    this.timers.forEach(t => { clearInterval(t); clearTimeout(t); });
  }
  private go(url: string) { this.router.navigateByUrl('/' + url.replace(/^\//, '')); }

  /** Port of the original inline page script. */
  private setup(): void {
    const root = this.host.nativeElement;
    const auth = this.auth, go = (u: string) => this.go(u);
    const $id = (id: string): any => root.querySelector('#' + id);
    const $q = (s: string): any => root.querySelector(s);
    const $qa = (s: string): any => root.querySelectorAll(s);
    const si = (fn: () => void, ms: number): any => { const t = setInterval(fn, ms); this.timers.push(t); return t; };
    const st = (fn: () => void, ms: number): any => { const t = setTimeout(fn, ms); this.timers.push(t); return t; };


      let params = new URLSearchParams(window.location.search);
      let orderId = params.get('orderId') || 'CRV-DEMO-SAMPLE';
      let fallbackAmount = params.get('amount') || '0';

      let displayOrderId = $id('display-order-id');
      let displayAmount = $id('display-amount');
      let displayCustomer = $id('display-customer');
      let btnPay = $id('btn-pay-action');
      let btnTrack = $id('btn-goto-tracking');

      displayOrderId.textContent = orderId;
      displayAmount.textContent = '₹' + parseFloat(fallbackAmount).toFixed(2);
      btnTrack.href = 'order-tracking.html?order=' + encodeURIComponent(orderId);

      // Fetch official order details from backend
      fetch('/api/payments/order-details/' + encodeURIComponent(orderId))
        .then((r: any) => { return r.json(); })
        .then((data: any) => {
          if (data.success && data.order) {
            displayAmount.textContent = '₹' + parseFloat(data.order.total).toFixed(2);
            displayCustomer.textContent = data.order.customerName || 'Valued Customer';
            if (data.order.status === 'Successful') {
              showSuccessState(data.order.transactionId || 'TXN-DEMO-ALREADY-PAID', data.order.total);
            }
          }
        })
        .catch(() => {
          // Fallback works with query params
        });

      btnPay.addEventListener('click', () => {
        showState('processing');
        btnPay.disabled = true;

        // Simulate short realistic network delay then hit server
        st(() => {
          fetch('/api/payments/complete-demo-payment', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ orderId: orderId })
          })
          .then((res: any) => { return res.json(); })
          .then((result: any) => {
            if (result.success) {
              showSuccessState(result.transactionId, result.amount);
            } else {
              alert(result.message || 'Payment simulation failed.');
              showState('initial');
              btnPay.disabled = false;
            }
          })
          .catch((err: any) => {
            console.error('Error completing payment:', err);
            // Standalone fallback
            let fallbackTxn = 'TXN-DEMO-' + Date.now().toString(36).toUpperCase();
            showSuccessState(fallbackTxn, fallbackAmount);
          });
        }, 1200);
      });

      function showState(st: any) {
        $id('state-initial').classList.toggle('active', st === 'initial');
        $id('state-processing').classList.toggle('active', st === 'processing');
        $id('state-success').classList.toggle('active', st === 'success');
      }

      function showSuccessState(txnId: any, amt: any) {
        showState('success');
        $id('success-amount').textContent = '₹' + parseFloat(amt || fallbackAmount).toFixed(2);
        $id('success-txn').textContent = txnId;
        $id('success-order').textContent = orderId;
      }
  }
}
