import { Component, ViewEncapsulation, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MiniCartComponent } from '../../shared/mini-cart.component';
import { TemplatePage } from '../../core/page';
import { CartService } from '../../core/cart.service';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-page-privacy-policy',
  imports: [RouterLink, MiniCartComponent],
  templateUrl: './privacy-policy.component.html',
  styles: ["\n        :root {\n            --crav-red: #D90019;\n            --crav-burgundy: #8F1420;\n            --crav-cream: #FFF9E9;\n            --crav-gold: #F5B900;\n            --crav-black: #080808;\n            --crav-white: #FFFFFF;\n        }\n\n        .policy-container {\n            max-width: 960px;\n            margin: 0 auto;\n        }\n\n        /* Mac-style glassmorphism container */\n        .glass-card {\n            background: rgba(255, 255, 255, 0.92);\n            backdrop-filter: blur(16px);\n            -webkit-backdrop-filter: blur(16px);\n            border: 1px solid rgba(255, 255, 255, 0.6);\n            border-radius: 20px;\n            padding: 40px;\n            box-shadow: 0 16px 40px rgba(0, 0, 0, 0.04), 0 1px 3px rgba(0,0,0,0.02);\n            margin-bottom: 32px;\n            position: relative;\n        }\n\n        .glass-badge {\n            display: inline-flex;\n            align-items: center;\n            gap: 6px;\n            padding: 6px 14px;\n            border-radius: 30px;\n            font-size: 12px;\n            font-weight: 700;\n            text-transform: uppercase;\n            letter-spacing: 0.8px;\n            background: rgba(217, 0, 25, 0.08);\n            color: var(--crav-red);\n            border: 1px solid rgba(217, 0, 25, 0.15);\n            margin-bottom: 16px;\n        }\n\n        .policy-section {\n            margin-bottom: 36px;\n        }\n\n        .policy-section:last-child {\n            margin-bottom: 0;\n        }\n\n        .policy-section h4 {\n            color: var(--crav-black);\n            font-size: 20px;\n            font-weight: 700;\n            margin-bottom: 14px;\n            display: flex;\n            align-items: center;\n            gap: 10px;\n        }\n\n        .policy-section h4 i {\n            color: var(--crav-red);\n            font-size: 18px;\n        }\n\n        .policy-section p, .policy-section li {\n            color: #444;\n            font-size: 15px;\n            line-height: 1.7;\n        }\n\n        .policy-section ul {\n            padding-left: 20px;\n            margin-bottom: 16px;\n        }\n\n        .policy-section li {\n            margin-bottom: 8px;\n        }\n\n        .notice-box {\n            background: var(--crav-cream);\n            border-left: 4px solid var(--crav-gold);\n            border-radius: 8px;\n            padding: 18px 20px;\n            margin: 20px 0;\n        }\n\n        .notice-box p {\n            margin: 0;\n            color: #634a00;\n            font-size: 14px;\n            line-height: 1.6;\n        }\n\n        @media (max-width: 768px) {\n            .glass-card {\n                padding: 24px 18px;\n                border-radius: 16px;\n            }\n        }\n    "],
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class PrivacyPolicyComponent extends TemplatePage {
  protected override readonly cartRuntime = true;
  readonly cart = inject(CartService);
  readonly auth = inject(AuthService);
}
