# Auth Sequence Flows

Back to [Documentation Index](../index.md)

## Login + Refresh + Revoke

```mermaid
flowchart TD
appClient[AndroidClient] -->|"POST /v1/auth/login"| authApi[AuthAPI]
authApi --> userStore[UserStore]
userStore --> authApi
authApi -->|"session(access+refresh)"| appClient
appClient -->|"POST /v1/auth/refresh"| authApi
authApi --> sessionStore[SessionStore]
sessionStore --> authApi
authApi -->|"rotated session"| appClient
appClient -->|"POST /v1/auth/logout"| authApi
authApi --> sessionStore
sessionStore --> authApi
authApi -->|"revoked"| appClient
```

## Registration + Verify Email

```mermaid
flowchart TD
registerClient[AndroidClient] -->|"POST /v1/auth/register"| regApi[AuthAPI]
regApi --> regUserStore[UserStore]
regApi --> verifyStore[VerificationStore]
regApi -->|"verification_required"| registerClient
registerClient -->|"POST /v1/auth/verify-email"| regApi
regApi --> verifyStore
regApi -->|"session(success)"| registerClient
```
