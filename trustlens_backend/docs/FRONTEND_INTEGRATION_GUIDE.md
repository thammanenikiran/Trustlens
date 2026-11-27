# TrustLens Frontend Integration Guide

This guide describes how the separately developed React/Vue/Angular frontend interacts with the TrustLens backend.

## 1. Authentication Flow & Session Management

TrustLens uses secure, server-managed sessions with `HttpOnly` cookies.

### Authentication Steps:
1. **Fetch CSRF Token**:
   Before sending modifying requests, invoke:
   `GET /api/v1/auth/csrf`
   This sets the `XSRF-TOKEN` cookie.
2. **Login**:
   `POST /api/v1/auth/login`
   ```json
   {
     "email": "user@example.com",
     "password": "UserPassword123!"
   }
   ```
   On success, the backend returns the authenticated `UserResponse` and sets the `TRUSTLENS_SESSION` HttpOnly cookie.
3. **Subsequent API Requests**:
   All subsequent requests must include:
   - `credentials: 'include'` (in `fetch`) or `withCredentials: true` (in Axios).
   - Header: `X-XSRF-TOKEN: <value_read_from_XSRF-TOKEN_cookie>`.
4. **Logout**:
   `POST /api/v1/auth/logout` terminates the session and clears all session cookies.

---

## 2. Standard API Response Structure

Every response is wrapped in `ApiResponse<T>`:
```json
{
  "success": true,
  "message": "Operation completed successfully",
  "data": { ... },
  "timestamp": "2026-11-26T14:00:00Z",
  "correlationId": "8f8e9184-4861-4fa3-9db8-fbbf0432130e"
}
```

In the event of an error:
```json
{
  "success": false,
  "message": "Resource not found with id: 'abc-123'",
  "data": null,
  "timestamp": "2026-11-26T14:00:01Z",
  "correlationId": "8f8e9184-4861-4fa3-9db8-fbbf0432130e"
}
```
Quote the `correlationId` when reviewing logs with the backend engineering team.
