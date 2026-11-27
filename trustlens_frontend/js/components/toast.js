/**
 * TrustLens Accessible Toast Notification System
 */

class ToastManager {
  constructor() {
    this.container = null;
    this.init();
  }

  init() {
    if (!document.querySelector('.toast-container')) {
      this.container = document.createElement('div');
      this.container.className = 'toast-container';
      this.container.setAttribute('aria-live', 'polite');
      this.container.setAttribute('aria-atomic', 'true');
      document.body.appendChild(this.container);
    } else {
      this.container = document.querySelector('.toast-container');
    }
  }

  show(message, type = 'info', duration = 4500) {
    if (!this.container) this.init();

    const toast = document.createElement('div');
    toast.className = `toast-item toast-${type}`;
    toast.setAttribute('role', 'alert');

    const iconMap = {
      success: '<i data-lucide="check-circle" style="color:var(--color-success)"></i>',
      error: '<i data-lucide="alert-circle" style="color:var(--color-danger)"></i>',
      warning: '<i data-lucide="alert-triangle" style="color:var(--color-warning)"></i>',
      info: '<i data-lucide="info" style="color:var(--color-info)"></i>'
    };

    toast.innerHTML = `
      <div class="toast-icon-wrap" style="display:flex;align-items:center;flex-shrink:0;">
        ${iconMap[type] || iconMap.info}
      </div>
      <div class="toast-message" style="flex-grow:1;line-height:1.4;">${this.escapeHtml(message)}</div>
      <button type="button" class="toast-close-btn" style="color:var(--color-text-muted);padding:2px;display:flex;" aria-label="Close">
        <i data-lucide="x" style="width:14px;height:14px;"></i>
      </button>
    `;

    this.container.appendChild(toast);

    if (window.lucide && typeof window.lucide.createIcons === 'function') {
      window.lucide.createIcons({ root: toast });
    }

    const removeToast = () => {
      toast.style.opacity = '0';
      toast.style.transform = 'translateX(20px)';
      toast.style.transition = 'all 200ms ease';
      setTimeout(() => {
        if (toast.parentNode) toast.parentNode.removeChild(toast);
      }, 200);
    };

    const closeBtn = toast.querySelector('.toast-close-btn');
    if (closeBtn) {
      closeBtn.addEventListener('click', removeToast);
    }

    if (duration > 0) {
      setTimeout(removeToast, duration);
    }
  }

  escapeHtml(str) {
    const div = document.createElement('div');
    div.textContent = str;
    return div.innerHTML;
  }

  success(msg, dur) { this.show(msg, 'success', dur); }
  error(msg, dur) { this.show(msg, 'error', dur); }
  warning(msg, dur) { this.show(msg, 'warning', dur); }
  info(msg, dur) { this.show(msg, 'info', dur); }
}

export const Toast = new ToastManager();
