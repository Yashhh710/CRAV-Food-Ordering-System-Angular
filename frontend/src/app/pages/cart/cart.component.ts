import { Component, ViewEncapsulation, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TemplatePage } from '../../core/page';
import { CartService, money } from '../../core/cart.service';
import { BtnIconsComponent } from '../../shared/btn-icons.component';
import { CartEmptyComponent, CartQtyComponent, CouponBoxComponent, SummaryRowsComponent } from '../../shared/mini-cart.component';
import { MiniCartComponent } from '../../shared/mini-cart.component';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-page-cart',
  imports: [RouterLink, MiniCartComponent, BtnIconsComponent, CartEmptyComponent, CartQtyComponent, CouponBoxComponent, SummaryRowsComponent],
  templateUrl: './cart.component.html',
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class CartComponent extends TemplatePage {
  protected override readonly cartRuntime = true;
  readonly cart = inject(CartService);
  readonly auth = inject(AuthService);
  readonly t = this.cart.totals;
  m = money;
  remove(e: Event, id: string) { e.preventDefault(); this.cart.removeItem(id); }
}
