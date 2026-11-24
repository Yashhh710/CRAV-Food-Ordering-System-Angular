import { Component, ViewEncapsulation, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MiniCartComponent } from '../../shared/mini-cart.component';
import { ProductCardDirective } from '../../shared/product-card.directive';
import { TemplatePage } from '../../core/page';
import { CartService } from '../../core/cart.service';

@Component({
  selector: 'app-page-burger',
  imports: [RouterLink, MiniCartComponent, ProductCardDirective],
  templateUrl: './burger.component.html',
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class BurgerComponent extends TemplatePage {
  protected override readonly cartRuntime = true;
  readonly cart = inject(CartService);
}
