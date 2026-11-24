import { Component, HostListener, inject } from '@angular/core';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { StyleLoader } from './core/style-loader.service';
import { UiState } from './core/ui-state.service';
import { CartService } from './core/cart.service';
import { UiLayerComponent } from './shared/ui-layer.component';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, UiLayerComponent],
  template: `<router-outlet /><app-ui-layer />`
})
export class App {
  private readonly styles = inject(StyleLoader);
  private readonly ui = inject(UiState);
  private readonly cart = inject(CartService);

  constructor() {
    inject(Router).events.pipe(filter(e => e instanceof NavigationEnd)).subscribe(() => this.styles.prune());
  }

  /**
   * Document-level click behaviour inherited from the multi-page site:
   *  - `href="#"` placeholders never navigate (they would otherwise resolve against <base href="/">),
   *  - on pages that ran crav_cart.js every `tel:` link / "Call Delivery Partner" button shows the call-failed dialog.
   */
  @HostListener('document:click', ['$event'])
  onDocumentClick(e: MouseEvent) {
    const t = e.target as HTMLElement;
    if (!t || !t.closest) return;
    const hash = t.closest('a[href="#"]');
    if (hash) { e.preventDefault(); return; }
    if (!this.ui.cartRuntime()) return;
    if (t.closest('.cc-call-partner-btn, a[href^="tel:"]')) {
      e.preventDefault(); e.stopPropagation();
      const orders = this.cart.getOrders();
      const wanted = new URLSearchParams(location.search).get('order');
      const order = orders.find(o => (wanted ? o.id === wanted : true));
      const name = order && order.deliveryBoy && order.deliveryBoy.name ? order.deliveryBoy.name : 'Delivery Partner';
      this.ui.callError.set(name);
      if (navigator.vibrate) { try { navigator.vibrate([150, 70, 150]); } catch { /* unsupported */ } }
      this.ui.toast('Mobile Error: Call could not be placed (Network Error)');
    }
  }
}
