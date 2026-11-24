import { Component, ViewEncapsulation, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MiniCartComponent } from '../../shared/mini-cart.component';
import { TemplatePage } from '../../core/page';
import { CartService } from '../../core/cart.service';

@Component({
  selector: 'app-page-blog-grid-right-sidebar',
  imports: [RouterLink, MiniCartComponent],
  templateUrl: './blog-grid-right-sidebar.component.html',
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class BlogGridRightSidebarComponent extends TemplatePage {
  protected override readonly cartRuntime = true;
  readonly cart = inject(CartService);
}
