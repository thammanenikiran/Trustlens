/**
 * TrustLens Cytoscape.js Provenance Graph Visualizer
 * Renders nodes: Source, Asset, Activity, Modification, Actor, Version, Verification, Signature
 * Shows genuine empty state when no provenance chain is recorded
 */

import { renderEmptyState } from './empty-state.js';

export class ProvenanceGraphComponent {
  constructor({
    containerSelector = '#cy-container',
    detailsPanelSelector = '#provenanceNodeDetails',
    onNodeSelected = null
  }) {
    this.container = typeof containerSelector === 'string'
      ? document.querySelector(containerSelector)
      : containerSelector;
    this.detailsPanel = typeof detailsPanelSelector === 'string'
      ? document.querySelector(detailsPanelSelector)
      : detailsPanelSelector;
    this.onNodeSelected = onNodeSelected;
    this.cy = null;
  }

  render(graphData) {
    if (!this.container) return;

    const hasElements = graphData && graphData.nodes && graphData.nodes.length > 0;

    if (!hasElements) {
      this.destroy();
      this.container.innerHTML = renderEmptyState({
        icon: 'git-commit',
        title: 'Provenance History Unavailable',
        description: 'No origin or cryptographic transformation chain has been recorded for this digital asset yet.'
      });
      if (window.lucide && typeof window.lucide.createIcons === 'function') {
        window.lucide.createIcons({ root: this.container });
      }
      return;
    }

    if (typeof window.cytoscape === 'undefined') {
      console.warn('Cytoscape.js is not loaded.');
      return;
    }

    this.container.innerHTML = '';

    const isDark = document.documentElement.getAttribute('data-theme') === 'dark';
    const bgNode = isDark ? '#142C49' : '#0B1729';
    const textColor = isDark ? '#F8FAFC' : '#0F172A';
    const edgeColor = isDark ? '#2DD4BF' : '#0D9488';

    const elements = [
      ...graphData.nodes.map(n => ({
        data: {
          id: n.id,
          label: n.label,
          type: n.type || 'asset',
          details: n
        }
      })),
      ...(graphData.edges || []).map(e => ({
        data: {
          id: e.id || `${e.source}-${e.target}`,
          source: e.source,
          target: e.target,
          label: e.label || ''
        }
      }))
    ];

    this.cy = window.cytoscape({
      container: this.container,
      elements,
      style: [
        {
          selector: 'node',
          style: {
            'label': 'data(label)',
            'background-color': bgNode,
            'color': textColor,
            'font-family': 'Inter',
            'font-size': '11px',
            'font-weight': '600',
            'text-valign': 'bottom',
            'text-margin-y': 6,
            'width': 36,
            'height': 36,
            'border-width': 2,
            'border-color': '#0D9488'
          }
        },
        {
          selector: 'node[type = "source"]',
          style: { 'border-color': '#2DD4BF', 'background-color': '#064E3B' }
        },
        {
          selector: 'node[type = "signature"]',
          style: { 'border-color': '#059669', 'background-color': '#065F46' }
        },
        {
          selector: 'node[type = "modification"]',
          style: { 'border-color': '#D97706', 'background-color': '#78350F' }
        },
        {
          selector: 'edge',
          style: {
            'width': 2,
            'line-color': edgeColor,
            'target-arrow-color': edgeColor,
            'target-arrow-shape': 'triangle',
            'curve-style': 'bezier',
            'label': 'data(label)',
            'font-size': '9px',
            'color': isDark ? '#94A3B8' : '#64748B',
            'text-rotation': 'autorotate'
          }
        },
        {
          selector: 'node:selected',
          style: {
            'border-color': '#2DD4BF',
            'border-width': 4
          }
        }
      ],
      layout: {
        name: 'breadthfirst',
        directed: true,
        padding: 40,
        spacingFactor: 1.5
      }
    });

    this.cy.on('tap', 'node', (evt) => {
      const node = evt.target;
      const details = node.data('details');
      this.showNodeDetails(details);
      if (typeof this.onNodeSelected === 'function') {
        this.onNodeSelected(details);
      }
    });
  }

  showNodeDetails(details) {
    if (!this.detailsPanel) return;

    this.detailsPanel.innerHTML = `
      <div class="card p-4">
        <h4 class="font-bold text-sm mb-3 text-teal">Node Provenance Metadata</h4>
        <div class="text-xs mb-2"><strong>ID:</strong> <code class="font-mono">${details.id || '—'}</code></div>
        <div class="text-xs mb-2"><strong>Type:</strong> <span class="badge badge-unverified">${details.type || 'Asset'}</span></div>
        <div class="text-xs mb-2"><strong>Actor / Issuer:</strong> ${details.actor || details.issuer || 'Unknown'}</div>
        <div class="text-xs mb-2"><strong>Timestamp:</strong> ${details.timestamp || 'Not recorded'}</div>
        <div class="text-xs mb-2"><strong>Cryptographic Hash:</strong> <code class="font-mono" style="word-break:break-all;">${details.hash || 'None'}</code></div>
        <div class="text-xs"><strong>Signature Status:</strong> ${details.signatureStatus || 'Unsigned'}</div>
      </div>
    `;
  }

  fit() { if (this.cy) this.cy.fit(); }
  zoomIn() { if (this.cy) this.cy.zoom(this.cy.zoom() * 1.2); }
  zoomOut() { if (this.cy) this.cy.zoom(this.cy.zoom() * 0.8); }

  destroy() {
    if (this.cy) {
      this.cy.destroy();
      this.cy = null;
    }
  }
}
