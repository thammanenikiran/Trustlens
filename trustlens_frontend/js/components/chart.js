/**
 * TrustLens Chart.js Component Wrapper
 * Strictly renders charts only when authentic backend data is provided
 * Displays clear empty state when no data is available
 */

import { renderEmptyState } from './empty-state.js';

export class ChartComponent {
  constructor(canvasOrSelector, config = {}) {
    this.canvas = typeof canvasOrSelector === 'string'
      ? document.querySelector(canvasOrSelector)
      : canvasOrSelector;
    this.config = config;
    this.chartInstance = null;
  }

  render(data, options = {}) {
    if (!this.canvas) return;

    const parent = this.canvas.parentElement;

    // Check if data is valid and non-empty
    const hasData = data && data.datasets && data.datasets.some(ds => ds.data && ds.data.length > 0 && ds.data.some(v => v > 0));

    if (!hasData) {
      this.destroy();
      this.canvas.style.display = 'none';

      // Remove any existing empty state container
      const existingEmpty = parent.querySelector('.chart-empty-state');
      if (existingEmpty) existingEmpty.remove();

      const emptyDiv = document.createElement('div');
      emptyDiv.className = 'chart-empty-state';
      emptyDiv.innerHTML = renderEmptyState({
        icon: 'bar-chart-2',
        title: 'No Activity Recorded',
        description: 'No verified investigation data is available to display at this time.'
      });
      parent.appendChild(emptyDiv);

      if (window.lucide && typeof window.lucide.createIcons === 'function') {
        window.lucide.createIcons({ root: emptyDiv });
      }
      return;
    }

    // Data exists, remove empty state if present
    const existingEmpty = parent.querySelector('.chart-empty-state');
    if (existingEmpty) existingEmpty.remove();
    this.canvas.style.display = 'block';

    if (typeof window.Chart === 'undefined') {
      console.warn('Chart.js library is not loaded.');
      return;
    }

    this.destroy();

    const isDark = document.documentElement.getAttribute('data-theme') === 'dark';
    const gridColor = isDark ? '#1E3A5F' : '#E2E8F0';
    const textColor = isDark ? '#94A3B8' : '#64748B';

    const mergedOptions = {
      responsive: true,
      maintainAspectRatio: false,
      plugins: {
        legend: {
          labels: { color: textColor, font: { family: 'Inter' } }
        }
      },
      scales: options.scales || {
        x: { grid: { color: gridColor }, ticks: { color: textColor } },
        y: { grid: { color: gridColor }, ticks: { color: textColor } }
      },
      ...options
    };

    this.chartInstance = new window.Chart(this.canvas, {
      type: this.config.type || 'line',
      data,
      options: mergedOptions
    });
  }

  destroy() {
    if (this.chartInstance) {
      this.chartInstance.destroy();
      this.chartInstance = null;
    }
  }
}
