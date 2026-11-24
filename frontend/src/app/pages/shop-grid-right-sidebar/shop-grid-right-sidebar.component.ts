import { Component, ViewEncapsulation } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ShopPage } from '../../core/shop-page';
import { MiniCartComponent } from '../../shared/mini-cart.component';
import { ProductCardDirective } from '../../shared/product-card.directive';

@Component({
  selector: 'app-page-shop-grid-right-sidebar',
  imports: [RouterLink, MiniCartComponent, ProductCardDirective],
  templateUrl: './shop-grid-right-sidebar.component.html',
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class ShopGridRightSidebarComponent extends ShopPage {}
