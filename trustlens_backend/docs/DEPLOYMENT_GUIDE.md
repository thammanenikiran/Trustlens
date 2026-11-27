# TrustLens Deployment Guide

## 1. Production Architecture Recommendations

For production environments:
```
[ Reverse Proxy / Load Balancer (Nginx / Cloudflare) ]
                      |
           (HTTPS Port 443 with TLS 1.3)
                      |
             [ TrustLens Backend ]
           (Spring Boot JAR, Port 8080)
             /                   \
   [ MySQL 8.0 Cluster ]     [ MinIO / AWS S3 ]
```

## 2. Production Checklist
1. **Activate Production Profile**: Set `SPRING_PROFILES_ACTIVE=prod`.
2. **Enforce HTTPS & Cookie Security**:
   - `SESSION_COOKIE_SECURE=true`
   - `SESSION_COOKIE_SAME_SITE=Strict`
3. **Database SSL**: Set `useSSL=true` and `verifyServerCertificate=true` in the JDBC connection string.
4. **Storage**: Configure `STORAGE_TYPE=s3` pointing to an authenticated AWS S3 bucket or private MinIO instance.
5. **Actuator Endpoints**: Keep `/actuator/health` and `/actuator/info` exposed only to internal monitoring networks.
6. **Graceful Shutdown**: Enabled by default in Spring Boot 3.3 (`server.shutdown=graceful`).
