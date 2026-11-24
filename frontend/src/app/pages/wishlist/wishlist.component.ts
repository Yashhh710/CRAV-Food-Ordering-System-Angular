import { Component, ViewEncapsulation, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TemplatePage } from '../../core/page';
import { CartService, money } from '../../core/cart.service';
import { AuthService } from '../../core/auth.service';
import { BtnIconsComponent } from '../../shared/btn-icons.component';
import { MiniCartComponent } from '../../shared/mini-cart.component';
import { ProductCardDirective } from '../../shared/product-card.directive';

@Component({
  selector: 'app-page-wishlist',
  imports: [RouterLink, MiniCartComponent, BtnIconsComponent, ProductCardDirective],
  templateUrl: './wishlist.component.html',
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class WishlistComponent extends TemplatePage {
  protected override readonly cartRuntime = true;
  readonly cart = inject(CartService);
  readonly auth = inject(AuthService);
  m = money;
  remove(e: Event, id: string) { e.preventDefault(); e.stopPropagation(); this.cart.removeFromWishlist(id); }
  step(e: Event, d: number) {
    const input = (e.currentTarget as HTMLElement).parentElement!.querySelector('input.number') as HTMLInputElement;
    input.value = String(Math.max(1, Math.min(99, (parseInt(input.value, 10) || 1) + d)));
  }
}
