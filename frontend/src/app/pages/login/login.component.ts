import { Component, ElementRef, AfterViewInit, OnDestroy, ViewEncapsulation, inject } from '@angular/core';
import { Router } from '@angular/router';
import { RouterLink } from '@angular/router';
import { MiniCartComponent } from '../../shared/mini-cart.component';
import { TemplatePage } from '../../core/page';
import { AuthService } from '../../core/auth.service';
import { CartService } from '../../core/cart.service';
import { UiState } from '../../core/ui-state.service';

declare const $: any;

@Component({
  selector: 'app-page-login',
  imports: [RouterLink, MiniCartComponent],
  templateUrl: './login.component.html',
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class LoginComponent extends TemplatePage {
  protected override readonly cartRuntime = true;
  readonly auth = inject(AuthService);
  readonly cart = inject(CartService);
  readonly ui = inject(UiState);
  private readonly router = inject(Router);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private timers: any[] = [];

  override ngAfterViewInit(): void {
    super.ngAfterViewInit();
    this.setup();
  }
  override ngOnDestroy(): void {
    super.ngOnDestroy();
    
    this.timers.forEach(t => { clearInterval(t); clearTimeout(t); });
  }
  private go(url: string) { this.router.navigateByUrl('/' + url.replace(/^\//, '')); }

  /** Port of the original inline page script. */
  private setup(): void {
    const root = this.host.nativeElement;
    const auth = this.auth, go = (u: string) => this.go(u);
    const $id = (id: string): any => root.querySelector('#' + id);
    const $q = (s: string): any => root.querySelector(s);
    const $qa = (s: string): any => root.querySelectorAll(s);
    const si = (fn: () => void, ms: number): any => { const t = setInterval(fn, ms); this.timers.push(t); return t; };
    const st = (fn: () => void, ms: number): any => { const t = setTimeout(fn, ms); this.timers.push(t); return t; };


                let loginForm = $id('crav-login-form');
                let alertMsg = $id('login-alert-msg');
                let submitBtn = $id('login-submit-btn');

                let params = new URLSearchParams(window.location.search);
                let redirectUrl = params.get('redirect') || auth.getRedirect() || 'index.html';

                loginForm.addEventListener('submit', (e: any) => {
                    e.preventDefault();
                    let email = $id('login-email').value.trim();
                    let password = $id('login-password').value;

                    alertMsg.style.display = 'block';
                    alertMsg.className = 'alert alert-info py-2 mb-20';
                    alertMsg.textContent = 'Logging in...';
                    submitBtn.disabled = true;

                    auth.login(email, password)
                        .then((res: any) => {
                            submitBtn.disabled = false;
                            if (res.success) {
                                alertMsg.className = 'alert alert-success py-2 mb-20';
                                alertMsg.textContent = 'Login successful! Redirecting...';
                                auth.clearRedirect();
                                st(() => {
                                    go(redirectUrl);
                                }, 800);
                            } else if (res.unverified) {
                                alertMsg.className = 'alert alert-warning py-2 mb-20';
                                alertMsg.innerHTML = res.message + '<br><a href="signup.html?verifyEmail=' + encodeURIComponent(email) + '" class="fw-bold color-primary">Click here to enter OTP</a>';
                            } else {
                                alertMsg.className = 'alert alert-danger py-2 mb-20';
                                alertMsg.textContent = res.message || 'Invalid email or password.';
                            }
                        })
                        .catch((err: any) => {
                            submitBtn.disabled = false;
                            alertMsg.className = 'alert alert-danger py-2 mb-20';
                            alertMsg.textContent = 'Server connection error. Please make sure CRAV server is running.';
                        });
                });

                // Forgot Password Toggle & Steps
                let loginBox = $id('login-box');
                let forgotBox = $id('forgot-box');
                let forgotAlert = $id('forgot-alert-msg');
                let formSendOtp = $id('form-send-reset-otp');
                let formDoReset = $id('form-do-reset-pass');
                let resetEmail = '';

                $id('btn-show-forgot').addEventListener('click', () => {
                    loginBox.style.display = 'none';
                    forgotBox.style.display = 'block';
                    forgotAlert.style.display = 'none';
                    formSendOtp.style.display = 'block';
                    formDoReset.style.display = 'none';
                });

                $id('btn-back-to-login').addEventListener('click', () => {
                    forgotBox.style.display = 'none';
                    loginBox.style.display = 'block';
                });

                // Step 1: Send Reset OTP
                formSendOtp.addEventListener('submit', (e: any) => {
                    e.preventDefault();
                    resetEmail = $id('forgot-email').value.trim();
                    let sendBtn = $id('btn-send-reset-code');
                    sendBtn.disabled = true;

                    forgotAlert.style.display = 'block';
                    forgotAlert.className = 'alert alert-info py-2 mb-20';
                    forgotAlert.textContent = 'Sending password reset code...';

                    fetch('/api/auth/forgot-password', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ email: resetEmail })
                    })
                    .then((r: any) => { return r.json(); })
                    .then((res: any) => {
                        sendBtn.disabled = false;
                        if (res.success) {
                            forgotAlert.className = 'alert alert-success py-2 mb-20';
                            forgotAlert.textContent = res.message;
                            formSendOtp.style.display = 'none';
                            formDoReset.style.display = 'block';
                        } else {
                            forgotAlert.className = 'alert alert-danger py-2 mb-20';
                            forgotAlert.textContent = res.message || 'Error requesting reset code.';
                        }
                    })
                    .catch(() => {
                        sendBtn.disabled = false;
                        forgotAlert.className = 'alert alert-danger py-2 mb-20';
                        forgotAlert.textContent = 'Server connection error.';
                    });
                });

                // Step 2: Submit OTP & New Password
                formDoReset.addEventListener('submit', (e: any) => {
                    e.preventDefault();
                    let otp = $id('reset-otp-input').value.trim();
                    let newPassword = $id('reset-new-password').value;
                    let submitBtn = $id('btn-submit-new-pass');
                    submitBtn.disabled = true;

                    forgotAlert.style.display = 'block';
                    forgotAlert.className = 'alert alert-info py-2 mb-20';
                    forgotAlert.textContent = 'Verifying OTP & updating password...';

                    fetch('/api/auth/reset-password', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({
                            email: resetEmail,
                            otp: otp,
                            newPassword: newPassword
                        })
                    })
                    .then((r: any) => { return r.json(); })
                    .then((res: any) => {
                        submitBtn.disabled = false;
                        if (res.success) {
                            forgotAlert.className = 'alert alert-success py-2 mb-20';
                            forgotAlert.textContent = res.message + ' You can now log in.';
                            st(() => {
                                forgotBox.style.display = 'none';
                                loginBox.style.display = 'block';
                                $id('login-email').value = resetEmail;
                                $id('login-password').value = '';
                                alertMsg.style.display = 'block';
                                alertMsg.className = 'alert alert-success py-2 mb-20';
                                alertMsg.textContent = 'Password reset! Please log in with your new password.';
                            }, 1500);
                        } else {
                            forgotAlert.className = 'alert alert-danger py-2 mb-20';
                            forgotAlert.textContent = res.message || 'Error resetting password.';
                        }
                    })
                    .catch(() => {
                        submitBtn.disabled = false;
                        forgotAlert.className = 'alert alert-danger py-2 mb-20';
                        forgotAlert.textContent = 'Server error during password reset.';
                    });
                });
  }
}
