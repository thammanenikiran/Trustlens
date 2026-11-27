/**
 * TrustLens Sidebar Navigation Component
 * Supports Collapsible Mode, Mobile Drawer, Active Link Tracking & Universal Logout
 */

import { AuthService } from '../core/auth.js';
import { Toast } from './toast.js';

export class SidebarController {
  constructor(sidebarSelector = '.sidebar') {
    this.sidebar = document.querySelector(sidebarSelector);
    if (!this.sidebar) return;

    this.toggleBtn = document.querySelector('#sidebarToggleBtn') || this.sidebar.querySelector('.sidebar-toggle-btn');
    this.mobileToggleBtn = document.querySelector('#mobileSidebarToggle');
    this.backdrop = document.querySelector('.mobile-nav-backdrop');

    this.init();
  }

  init() {
    // Restore collapsed state from user preference
    const isCollapsed = localStorage.getItem('trustlens_sidebar_collapsed') === 'true';
    if (isCollapsed && window.innerWidth >= 1024) {
      this.sidebar.classList.add('collapsed');
    }

    if (this.toggleBtn) {
      this.toggleBtn.addEventListener('click', () => this.toggleCollapse());
    }

    if (this.mobileToggleBtn) {
      this.mobileToggleBtn.addEventListener('click', () => this.toggleMobile());
    }

    if (this.backdrop) {
      this.backdrop.addEventListener('click', () => this.closeMobile());
    }

    this.highlightActiveLink();
    this.bindLogout();
  }

  toggleCollapse() {
    this.sidebar.classList.toggle('collapsed');
    const isCollapsed = this.sidebar.classList.contains('collapsed');
    localStorage.setItem('trustlens_sidebar_collapsed', isCollapsed);
  }

  toggleMobile() {
    this.sidebar.classList.toggle('mobile-open');
    if (this.backdrop) {
      this.backdrop.classList.toggle('active', this.sidebar.classList.contains('mobile-open'));
    }
  }

  closeMobile() {
    this.sidebar.classList.remove('mobile-open');
    if (this.backdrop) {
      this.backdrop.classList.remove('active');
    }
  }

  highlightActiveLink() {
    const currentPath = window.location.pathname;
    const navLinks = this.sidebar.querySelectorAll('.sidebar-nav-item');
    navLinks.forEach(link => {
      const href = link.getAttribute('href');
      if (href && (currentPath.endsWith(href) || (href !== '/' && currentPath.includes(href)))) {
        link.classList.add('active');
      }
    });
  }

  bindLogout() {
    const logoutTriggers = document.querySelectorAll('#btnLogout, .sidebar-footer a[href*="login.html"], [data-action="logout"]');
    logoutTriggers.forEach(el => {
      el.addEventListener('click', async (e) => {
        e.preventDefault();
        try {
          await AuthService.logout();
          Toast.info('Logged out successfully.');
        } catch (_) {}
        window.location.href = '/pages/auth/login.html';
      });
    });
  }
}
