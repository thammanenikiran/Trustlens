/**
 * TrustLens Reusable Empty State Generator
 * Standardized for honest system state representation
 */

export function renderEmptyState({
  icon = 'inbox',
  title = 'No Data Available',
  description = 'No records are currently present in the system.',
  actionText = null,
  actionHref = null,
  actionId = null
}) {
  const actionButton = actionText
    ? (actionHref
        ? `<a href="${actionHref}" class="btn btn-primary btn-sm empty-state-action">${actionText}</a>`
        : `<button type="button" id="${actionId || 'emptyStateBtn'}" class="btn btn-primary btn-sm empty-state-action">${actionText}</button>`)
    : '';

  return `
    <div class="empty-state">
      <div class="empty-state-icon">
        <i data-lucide="${icon}"></i>
      </div>
      <h3 class="empty-state-title">${title}</h3>
      <p class="empty-state-desc">${description}</p>
      ${actionButton}
    </div>
  `;
}

export function renderServiceUnavailableState({
  serviceName = 'Backend Analysis Service',
  retryActionId = 'btnRetryService'
}) {
  return renderEmptyState({
    icon: 'server-off',
    title: 'Service Not Connected',
    description: `The ${serviceName} is currently offline or unreachable. Please verify your backend server connection.`,
    actionText: 'Retry Connection',
    actionId: retryActionId
  });
}
