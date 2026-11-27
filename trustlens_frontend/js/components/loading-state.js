/**
 * TrustLens Loading State Generators
 * Respects strict requirements: No fake progress percentages
 */

export function renderIndeterminateLoader(message = 'Processing request...') {
  return `
    <div class="p-6 text-center" style="display:flex;flex-direction:column;align-items:center;gap:12px;">
      <div style="width:36px;height:36px;border:3px solid var(--color-border);border-top-color:var(--color-primary-teal);border-radius:50%;animation:spin 0.8s linear infinite;"></div>
      <p style="font-size:var(--font-size-sm);color:var(--color-text-secondary);margin:0;">${message}</p>
      <div class="progress-bar-wrapper progress-bar-indeterminate" style="width:200px;margin-top:4px;">
        <div class="progress-bar-fill"></div>
      </div>
    </div>
    <style>
      @keyframes spin { 0% { transform: rotate(0deg); } 100% { transform: rotate(360deg); } }
    </style>
  `;
}

export function renderSkeletonRows(count = 5) {
  let rows = '';
  for (let i = 0; i < count; i++) {
    rows += `
      <tr>
        <td colspan="100%">
          <div style="height:20px;background:linear-gradient(90deg, var(--color-surface-subtle) 25%, var(--color-border) 50%, var(--color-surface-subtle) 75%);background-size:200% 100%;animation:skeleton 1.5s infinite;border-radius:4px;"></div>
        </td>
      </tr>
    `;
  }
  return `
    ${rows}
    <style>
      @keyframes skeleton { 0% { background-position: 200% 0; } 100% { background-position: -200% 0; } }
    </style>
  `;
}
