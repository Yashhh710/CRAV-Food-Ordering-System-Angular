import { Component, ElementRef, AfterViewInit, OnDestroy, ViewEncapsulation, inject } from '@angular/core';
import { Router } from '@angular/router';
import { RouterLink } from '@angular/router';
import { TemplatePage } from '../../core/page';
import { AuthService } from '../../core/auth.service';
import { CartService } from '../../core/cart.service';
import { UiState } from '../../core/ui-state.service';

declare const $: any;

@Component({
  selector: 'app-page-admin-login',
  imports: [RouterLink],
  templateUrl: './admin-login.component.html',
  styles: ["\n    :root {\n      --crav-red: #D90019;\n      --crav-burgundy: #8F1420;\n      --crav-cream: #FFF9E9;\n      --crav-black: #080808;\n      --crav-card-bg: #111111;\n      --crav-border: rgba(255, 255, 255, 0.1);\n    }\n\n    * { box-sizing: border-box; margin: 0; padding: 0; }\n\n    body {\n      font-family: 'Poppins', sans-serif;\n      background: radial-gradient(ellipse at 50% 20%, #1f0b0d 0%, #0d0405 50%, #050203 100%);\n      color: #fff;\n      min-height: 100vh;\n      display: flex;\n      align-items: center;\n      justify-content: center;\n      padding: 30px 16px;\n      position: relative;\n      overflow-x: hidden;\n    }\n\n    /* Ambient glow */\n    body::before {\n      content: '';\n      position: absolute;\n      width: 500px;\n      height: 500px;\n      border-radius: 50%;\n      background: radial-gradient(circle, rgba(217, 0, 25, 0.15) 0%, transparent 70%);\n      top: -100px;\n      right: -100px;\n      pointer-events: none;\n    }\n    body::after {\n      content: '';\n      position: absolute;\n      width: 400px;\n      height: 400px;\n      border-radius: 50%;\n      background: radial-gradient(circle, rgba(143, 20, 32, 0.2) 0%, transparent 70%);\n      bottom: -80px;\n      left: -80px;\n      pointer-events: none;\n    }\n\n    .login-container {\n      width: 100%;\n      max-width: 520px;\n      background: rgba(18, 18, 20, 0.92);\n      backdrop-filter: blur(25px);\n      -webkit-backdrop-filter: blur(25px);\n      border: 1px solid var(--crav-border);\n      border-radius: 24px;\n      padding: 40px 36px;\n      box-shadow: 0 25px 60px rgba(0, 0, 0, 0.7), 0 0 40px rgba(217, 0, 25, 0.12);\n      position: relative;\n      z-index: 2;\n    }\n\n    .brand-header {\n      text-align: center;\n      margin-bottom: 24px;\n    }\n\n    .brand-logo {\n      width: 68px;\n      height: 68px;\n      margin: 0 auto 12px;\n      display: flex;\n      align-items: center;\n      justify-content: center;\n      background: rgba(217, 0, 25, 0.12);\n      border: 1px solid rgba(217, 0, 25, 0.3);\n      border-radius: 18px;\n      padding: 10px;\n    }\n\n    .brand-logo img {\n      max-width: 100%;\n      max-height: 100%;\n      object-fit: contain;\n    }\n\n    .brand-title {\n      font-family: 'Montserrat', sans-serif;\n      font-size: 24px;\n      font-weight: 800;\n      letter-spacing: -0.5px;\n      color: #fff;\n      margin-bottom: 3px;\n    }\n\n    .brand-title span {\n      color: var(--crav-red);\n    }\n\n    .brand-subtitle {\n      font-size: 12px;\n      color: #a0a0a5;\n      text-transform: uppercase;\n      letter-spacing: 1.2px;\n      font-weight: 600;\n    }\n\n    /* Auth Tab Navigation */\n    .auth-tabs {\n      display: flex;\n      gap: 8px;\n      background: rgba(255, 255, 255, 0.05);\n      padding: 5px;\n      border-radius: 14px;\n      margin-bottom: 24px;\n      border: 1px solid rgba(255, 255, 255, 0.08);\n    }\n    .auth-tab-btn {\n      flex: 1;\n      padding: 10px;\n      border: none;\n      background: transparent;\n      color: #a1a1aa;\n      font-size: 13px;\n      font-weight: 600;\n      border-radius: 10px;\n      cursor: pointer;\n      transition: all 0.2s ease;\n      text-align: center;\n      display: flex;\n      align-items: center;\n      justify-content: center;\n      gap: 7px;\n    }\n    .auth-tab-btn.active {\n      background: var(--crav-red);\n      color: #fff;\n      box-shadow: 0 4px 14px rgba(217, 0, 25, 0.4);\n    }\n    .auth-tab-btn:hover:not(.active) {\n      color: #fff;\n      background: rgba(255, 255, 255, 0.04);\n    }\n\n    .form-group {\n      margin-bottom: 18px;\n    }\n\n    .form-label {\n      font-size: 12.5px;\n      font-weight: 600;\n      color: #e0e0e0;\n      margin-bottom: 6px;\n      display: flex;\n      justify-content: space-between;\n      align-items: center;\n    }\n\n    .input-wrapper {\n      position: relative;\n      display: flex;\n      align-items: center;\n    }\n\n    .input-icon {\n      position: absolute;\n      left: 15px;\n      color: #71717a;\n      font-size: 14px;\n      pointer-events: none;\n    }\n\n    .form-control, .form-select {\n      background: rgba(255, 255, 255, 0.05);\n      border: 1px solid rgba(255, 255, 255, 0.12);\n      border-radius: 12px;\n      color: #fff;\n      font-size: 13.5px;\n      padding: 12px 14px 12px 42px;\n      transition: all 0.2s ease;\n      height: auto;\n    }\n\n    .form-control:focus, .form-select:focus {\n      background: rgba(255, 255, 255, 0.08);\n      border-color: var(--crav-red);\n      box-shadow: 0 0 0 3px rgba(217, 0, 25, 0.25);\n      color: #fff;\n    }\n\n    .form-control::placeholder {\n      color: #636369;\n    }\n\n    .form-select option {\n      background: #18181b;\n      color: #fff;\n    }\n\n    .toggle-password {\n      position: absolute;\n      right: 15px;\n      color: #71717a;\n      cursor: pointer;\n      font-size: 14px;\n    }\n    .toggle-password:hover {\n      color: #fff;\n    }\n\n    .btn-submit {\n      width: 100%;\n      background: linear-gradient(135deg, var(--crav-red) 0%, var(--crav-burgundy) 100%);\n      color: #fff;\n      border: none;\n      border-radius: 12px;\n      padding: 13px;\n      font-weight: 700;\n      font-size: 14.5px;\n      letter-spacing: 0.4px;\n      display: flex;\n      align-items: center;\n      justify-content: center;\n      gap: 10px;\n      cursor: pointer;\n      transition: all 0.25s ease;\n      box-shadow: 0 10px 25px rgba(217, 0, 25, 0.35);\n      margin-top: 14px;\n    }\n\n    .btn-submit:hover {\n      transform: translateY(-2px);\n      box-shadow: 0 14px 30px rgba(217, 0, 25, 0.5);\n      color: #fff;\n    }\n\n    .btn-submit:disabled {\n      opacity: 0.65;\n      cursor: not-allowed;\n      transform: none;\n    }\n\n    .alert {\n      border-radius: 12px;\n      font-size: 13px;\n      padding: 12px 16px;\n      display: none;\n      margin-bottom: 20px;\n      line-height: 1.5;\n    }\n    .alert-danger {\n      background: rgba(217, 0, 25, 0.15);\n      border: 1px solid rgba(217, 0, 25, 0.4);\n      color: #ff858d;\n    }\n    .alert-warning {\n      background: rgba(245, 158, 11, 0.15);\n      border: 1px solid rgba(245, 158, 11, 0.4);\n      color: #fcd34d;\n    }\n    .alert-success {\n      background: rgba(34, 197, 94, 0.15);\n      border: 1px solid rgba(34, 197, 94, 0.4);\n      color: #86efac;\n    }\n\n    .role-hint-card {\n      background: rgba(255, 255, 255, 0.03);\n      border: 1px solid rgba(255, 255, 255, 0.08);\n      border-radius: 10px;\n      padding: 10px 14px;\n      font-size: 12px;\n      color: #94a3b8;\n      margin-top: 6px;\n      line-height: 1.4;\n    }\n\n    .security-notice {\n      margin-top: 24px;\n      padding-top: 18px;\n      border-top: 1px solid rgba(255, 255, 255, 0.08);\n      text-align: center;\n    }\n\n    .security-badge {\n      display: inline-flex;\n      align-items: center;\n      gap: 6px;\n      font-size: 11.5px;\n      color: #a1a1aa;\n      background: rgba(255, 255, 255, 0.04);\n      border: 1px solid rgba(255, 255, 255, 0.08);\n      padding: 5px 12px;\n      border-radius: 20px;\n      margin-bottom: 8px;\n    }\n\n    .security-badge i {\n      color: var(--crav-red);\n    }\n\n    .back-home {\n      display: block;\n      text-align: center;\n      margin-top: 14px;\n      font-size: 12.5px;\n      color: #71717a;\n      text-decoration: none;\n      transition: color 0.2s;\n    }\n    .back-home:hover {\n      color: #fff;\n    }\n  "],
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class AdminLoginComponent {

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

  switchTab(tab: string) {
    const root = this.host.nativeElement;
    const $id = (id: string) => root.querySelector('#' + id) as HTMLElement;
    ['errorAlert', 'warningAlert', 'successAlert'].forEach(id => { $id(id).style.display = 'none'; });
    const login = tab === 'login';
    $id('loginSection').style.display = login ? 'block' : 'none';
    $id('requestSection').style.display = login ? 'none' : 'block';
    $id('tabLoginBtn').classList.toggle('active', login);
    $id('tabRequestBtn').classList.toggle('active', !login);
  }

  updateRoleHint() {
    const root = this.host.nativeElement;
    const val = (root.querySelector('#reqRole') as HTMLSelectElement).value;
    const hints: Record<string, string> = {
      DELIVERY_BOY: '🛵 Unlocks ONLY the Delivery Partner Console. You will see only your assigned orders, customer drop addresses, and live delivery status controls.',
      KITCHEN_STAFF: '🍳 Unlocks ONLY the Kitchen Display System (KDS). You will see real-time food tickets, preparation instructions, and cooking status timers.',
      ORDER_MANAGER: '📦 Unlocks Order Management & Dispatch. You will be able to review, accept/reject incoming orders, and assign drivers.',
      INVENTORY_MANAGER: '🥩 Unlocks Inventory & Stock Intake. You will manage raw ingredient counts, packaging stock, and low-inventory warnings.',
      CASHIER: '💳 Unlocks Payments & Billing. You will manage physical cash collection, record payments, and print thermal receipts.',
      CUSTOMER_SUPPORT: '🎧 Unlocks Customer Directory & Feedback moderation. You will handle customer inquiries and view order lookup.',
      RESTAURANT_MANAGER: '👔 Unlocks Operational Overview, Kitchen monitoring, and Daily Reports.'
    };
    (root.querySelector('#roleHintText') as HTMLElement).textContent =
      hints[val] || 'The Super Admin will review and unlock only that operational section for your account.';
  }

  /** Port of the original inline page script. */
  private setup(): void {
    const root = this.host.nativeElement;
    const auth = this.auth, go = (u: string) => this.go(u);
    const $id = (id: string): any => root.querySelector('#' + id);
    const $q = (s: string): any => root.querySelector(s);
    const $qa = (s: string): any => root.querySelectorAll(s);
    const si = (fn: () => void, ms: number): any => { const t = setInterval(fn, ms); this.timers.push(t); return t; };
    const st = (fn: () => void, ms: number): any => { const t = setTimeout(fn, ms); this.timers.push(t); return t; };

// Auto-redirect if already logged in with privileged token
      let existingToken = localStorage.getItem('crav_admin_token');
      let existingUser = localStorage.getItem('crav_admin_user');
      if (existingToken && existingUser) {
        try {
          let userObj = JSON.parse(existingUser);
          if (userObj && userObj.role && userObj.role.toUpperCase() !== 'CUSTOMER') {
            go('admin.html');
            return;
          }
        } catch(e) {}
      }

      let loginForm = $id('adminLoginForm');
      let emailInput = $id('adminEmail');
      let passInput = $id('adminPassword');
      let loginBtn = $id('loginBtn');
      let btnText = $id('btnText');
      let btnIcon = $id('btnIcon');

      let requestForm = $id('requestAccessForm');
      let requestBtn = $id('requestBtn');
      let reqBtnText = $id('reqBtnText');
      let reqBtnIcon = $id('reqBtnIcon');

      let errorAlert = $id('errorAlert');
      let warningAlert = $id('warningAlert');
      let successAlert = $id('successAlert');
      let togglePass = $id('togglePassword');

      togglePass.addEventListener('click', () => {
        if (passInput.type === 'password') {
          passInput.type = 'text';
          togglePass.classList.replace('fa-eye', 'fa-eye-slash');
        } else {
          passInput.type = 'password';
          togglePass.classList.replace('fa-eye-slash', 'fa-eye');
        }
      });

      function showError(msg: any) {
        errorAlert.textContent = msg;
        errorAlert.style.display = 'block';
        warningAlert.style.display = 'none';
        successAlert.style.display = 'none';
      }

      function showWarning(msg: any) {
        warningAlert.textContent = msg;
        warningAlert.style.display = 'block';
        errorAlert.style.display = 'none';
        successAlert.style.display = 'none';
      }

      function showSuccess(msg: any) {
        successAlert.textContent = msg;
        successAlert.style.display = 'block';
        errorAlert.style.display = 'none';
        warningAlert.style.display = 'none';
      }

      // Handle Sign In
      loginForm.addEventListener('submit', async (e: any) => {
        e.preventDefault();
        errorAlert.style.display = 'none';
        warningAlert.style.display = 'none';
        successAlert.style.display = 'none';

        let email = emailInput.value.trim();
        let password = passInput.value;

        if (!email || !password) {
          showError('Please enter both your email and password.');
          return;
        }

        loginBtn.disabled = true;
        btnText.textContent = 'Verifying credentials...';
        btnIcon.className = 'fa-solid fa-spinner fa-spin';

        try {
          let res = await fetch('/api/admin/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email: email, password: password })
          });

          let data = await res.json();

          if (!res.ok || !data.success) {
            if (data.isPending) {
              showWarning(data.message);
            } else {
              showError(data.message || 'Authentication failed. Please verify your credentials.');
            }
            loginBtn.disabled = false;
            btnText.textContent = 'Sign In to Station';
            btnIcon.className = 'fa-solid fa-arrow-right-to-bracket';
            return;
          }

          // Save admin token and user info
          localStorage.setItem('crav_admin_token', data.token);
          localStorage.setItem('crav_admin_user', JSON.stringify(data.user));

          showSuccess('Authenticated! Unlocking station for ' + (data.user.role || '').replace(/_/g, ' ') + '...');
          btnText.textContent = 'Launching Station...';
          btnIcon.className = 'fa-solid fa-check';

          st(() => {
            go('admin.html');
          }, 800);

        } catch (err) {
          showError('Network error connecting to authentication server.');
          loginBtn.disabled = false;
          btnText.textContent = 'Sign In to Station';
          btnIcon.className = 'fa-solid fa-arrow-right-to-bracket';
        }
      });

      // Handle Request Staff Access
      requestForm.addEventListener('submit', async (e: any) => {
        e.preventDefault();
        errorAlert.style.display = 'none';
        warningAlert.style.display = 'none';
        successAlert.style.display = 'none';

        let fname = $id('reqFname').value.trim();
        let lname = $id('reqLname').value.trim();
        let email = $id('reqEmail').value.trim();
        let phone = $id('reqPhone').value.trim();
        let role = $id('reqRole').value;
        let pass = $id('reqPassword').value;
        let pass2 = $id('reqPasswordConfirm').value;

        if (!role) {
          showError('Please select the station/role you want to apply for.');
          return;
        }

        if (pass !== pass2) {
          showError('Passwords do not match. Please re-enter.');
          return;
        }

        requestBtn.disabled = true;
        reqBtnText.textContent = 'Submitting application...';
        reqBtnIcon.className = 'fa-solid fa-spinner fa-spin';

        try {
          let res = await fetch('/api/admin/auth/request-access', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
              firstName: fname,
              lastName: lname,
              email: email,
              phone: phone,
              requestedRole: role,
              password: pass
            })
          });

          let data = await res.json();

          if (!res.ok || !data.success) {
            showError(data.message || 'Error submitting access request.');
            requestBtn.disabled = false;
            reqBtnText.textContent = 'Submit Request to Admin';
            reqBtnIcon.className = 'fa-solid fa-paper-plane';
            return;
          }

          showSuccess('🎉 ' + data.message);
          requestForm.reset();
          requestBtn.disabled = false;
          reqBtnText.textContent = 'Submit Request to Admin';
          reqBtnIcon.className = 'fa-solid fa-paper-plane';

          // Switch back to login tab after 2.5s with email prefilled
          st(() => {
            emailInput.value = email;
            this.switchTab('login');
            showWarning('Your application is pending. When the Super Admin approves it, you can log in right here.');
          }, 2500);

        } catch (err) {
          showError('Network error submitting request. Please try again.');
          requestBtn.disabled = false;
          reqBtnText.textContent = 'Submit Request to Admin';
          reqBtnIcon.className = 'fa-solid fa-paper-plane';
        }
      });
  }
}
