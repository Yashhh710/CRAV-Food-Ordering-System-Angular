import { Component, ViewEncapsulation } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ShopPage } from '../../core/shop-page';
import { BtnIconsComponent } from '../../shared/btn-icons.component';
import { MiniCartComponent } from '../../shared/mini-cart.component';
import { ProductCardDirective } from '../../shared/product-card.directive';

@Component({
  selector: 'app-page-shop-list',
  imports: [RouterLink, MiniCartComponent, BtnIconsComponent, ProductCardDirective],
  templateUrl: './shop-list.component.html',
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class ShopListComponent extends ShopPage {}
