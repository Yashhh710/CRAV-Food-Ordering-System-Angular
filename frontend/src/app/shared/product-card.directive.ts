import { Directive, ElementRef, OnInit, effect, inject } from '@angular/core';
import { CartService, num, slug } from '../core/cart.service';
import { UiState } from '../core/ui-state.service';

/**
 * Behaviour of every product card (`.product-card`, `.product-card-2`, `.product-list-card`):
 *  - injects the heart/wishlist toggle button (was `ensureWishlistButtons`),
 *  - reads name / price / image from the card for add-to-cart and wishlist (was `readCard`),
 *  - opens the mini cart after adding (was `openMini`).
 * Works on both static cards and the ones rendered from data, exactly like the original delegated handlers.
 */
@Directive({
  selector: '.product-card, .product-card-2, .product-list-card',
  host: { '(click)': 'onClick($event)' }
})
export class ProductCardDirective implements OnInit {
  private readonly el = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly cart = inject(CartService);
  private readonly ui = inject(UiState);
  private heart: HTMLButtonElement | null = null;

  constructor() {
    effect(() => {
      this.cart.wishlist();
      if (!this.heart) return;
      const d = this.read();
      const saved = !!(d && this.cart.inWishlist(d.item.id, d.item.name));
      this.heart.classList.toggle('active', saved);
      const icon = this.heart.querySelector('i');
      if (icon) icon.className = saved ? 'fa-solid fa-heart' : 'fa-regular fa-heart';
    });
  }

  ngOnInit() {
    const card = this.el.nativeElement;
    if (card.querySelector('.remove-from-wishlist-btn') || card.querySelector('.wishlist-toggle-btn')) {
      this.heart = card.querySelector('.wishlist-toggle-btn');
      return;
    }
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'wishlist-toggle-btn';
    btn.title = 'Save to Wishlist';
    btn.setAttribute('aria-label', 'Save to Wishlist');
    btn.innerHTML = '<i class="fa-regular fa-heart"></i>';
    card.style.position = 'relative';
    card.insertBefore(btn, card.firstChild);
    this.heart = btn;
  }

  /** Card data: prefers the data-* attributes of the surrounding `.item-card`, else scrapes the markup. */
  private read() {
    const inner = this.el.nativeElement;
    const card = inner;
    let id = card.getAttribute('data-id'), name = card.getAttribute('data-name');
    let price = card.getAttribute('data-price'), img = card.getAttribute('data-img');
    if (!name) { const t = card.querySelector('.title, h4 a, h5 a, h6 a, h4, h5'); name = t ? (t.textContent || '').trim() : ''; }
    if (!price) {
      const cands = Array.from(card.querySelectorAll('.price-cart h5, .price, h3, h4, h5, h6, p'));
      for (const c of cands) {
        const m = /\u20B9\s*([\d.,]+)/.exec(c.textContent || '');
        if (m) { price = m[1].replace(/,/g, ''); break; }
      }
    }
    if (!img) {
      const im = Array.from(card.querySelectorAll('img')).filter(x => !/shopping-cart/.test(x.getAttribute('src') || ''))[0];
      img = im ? im.getAttribute('src') : '';
    }
    if (!name || !num(price)) return null;
    const qtyInput = card.querySelector('input.number') as HTMLInputElement | null;
    return { item: { id: id || slug(name), name, price: num(price), img: img || '' },
      qty: qtyInput ? parseInt(qtyInput.value, 10) || 1 : 1, qtyInput };
  }

  onClick(e: Event) {
    const t = e.target as HTMLElement;
    if (t.closest('.wishlist-toggle-btn')) {
      e.preventDefault(); e.stopPropagation();
      const d = this.read();
      if (d) this.cart.toggleWishlist(d.item);
      return;
    }
    if (t.closest('.cart-btn')) {
      const d = this.read();
      if (d) {
        this.cart.addItem(d.item, d.qty);
        if (d.qtyInput) d.qtyInput.value = '1';
        this.ui.toast(d.item.name + ' added to cart');
        setTimeout(() => this.openMini(), 0);
      }
    }
  }

  private openMini() {
    if (document.body.classList.contains('show-sidebar-cart')) return;
    document.body.classList.add('show-sidebar-cart');
    const cur = document.getElementById('sidebar-cart-curtain');
    if (cur) cur.style.display = 'block';
  }
}
