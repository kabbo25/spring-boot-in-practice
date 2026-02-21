# Jakarta Mail SMTP Debugging Guide

A practical troubleshooting guide for Spring Boot mail configuration, based on a real debugging session where `JavaMailSenderImpl.testConnection()` falsely reported success with invalid Gmail credentials.

## Tech Stack

- **Spring Boot** 4.0.2
- **Jakarta Mail** (via `spring-boot-starter-mail`)
- **Angus Mail** 2.0.5 (Eclipse's Jakarta Mail implementation)
- **Gmail SMTP** (smtp.gmail.com:587)

## The Problem

`JavaMailSenderImpl.testConnection()` always returns success, even with obviously wrong SMTP credentials.

```java
@PostMapping("/mail-test")
public String test(Model model) {
    try {
        javaMailSender.testConnection();          // always succeeds!
        model.addAttribute("status", "success");
    } catch (Exception e) {
        model.addAttribute("status", "error");
        model.addAttribute("message", e.getMessage());
    }
    return "mail-test";
}
```

Configuration that **looked correct** but was silently broken:

```yaml
spring:
  mail:
    host: smtp.gmail.com
    port: 587
    username: ${email:kabbo}
    password: ${password:kabbo}
    properties:
      mail:
        smtp:
          auth: true
          starttls:
            enabled: true    # <-- THE BUG (spot it?)
    protocol: smtp
```

## Root Cause

**The property `mail.smtp.starttls.enabled` does not exist in Jakarta Mail.** The correct property is `mail.smtp.starttls.enable` (no trailing 'd').

Jakarta Mail silently ignores unknown properties. With STARTTLS never activating:

1. Client connects to Gmail on port 587 (plaintext)
2. Client sends `EHLO`
3. Gmail responds with capabilities but **only advertises `AUTH` over TLS**
4. Without TLS, client sees no `AUTH` capability
5. Client skips authentication entirely
6. `testConnection()` succeeds — it connected, just never authenticated

### Why This Happens

| Layer | Property Convention | Example |
|-------|-------------------|---------|
| **Spring Boot** | uses `enabled` (adjective) | `server.ssl.enabled=true` |
| **Jakarta Mail** | uses `enable` (verb) | `mail.smtp.starttls.enable=true` |

Spring Boot's `spring.mail.properties.*` passes values directly to Jakarta Mail's `Session` without translation. Spring Boot does **not** convert `enabled` → `enable`.

## The Fix

```yaml
# WRONG - silently ignored by Jakarta Mail
starttls:
  enabled: true

# CORRECT - Jakarta Mail recognizes this
starttls:
  enable: true
```

One character. No error. No warning. Hours of debugging.

## Debugging Methodology

### Step 1: Dump the Bean Configuration

Before guessing, verify what the `JavaMailSenderImpl` actually holds at runtime:

```java
System.out.println("Host:     [" + javaMailSender.getHost() + "]");
System.out.println("Port:     [" + javaMailSender.getPort() + "]");
System.out.println("Username: [" + javaMailSender.getUsername() + "]");
System.out.println("Password: [" + javaMailSender.getPassword() + "]");
System.out.println("Protocol: [" + javaMailSender.getProtocol() + "]");
System.out.println("Props:    " + javaMailSender.getJavaMailProperties());
```

This rules out placeholder resolution issues (e.g., `${email:}` resolving to empty string → null credentials → auth skipped).

### Step 2: Enable SMTP Protocol Trace

This is the most powerful diagnostic. Add to your properties:

```yaml
spring:
  mail:
    properties:
      mail:
        debug: true
```

Or set it programmatically:

```java
javaMailSender.getJavaMailProperties().put("mail.debug", "true");
```

This prints the raw SMTP conversation to stdout.

### Step 3: Read the SMTP Trace

**Broken trace** (STARTTLS never fires):
```
EHLO localhost
250-smtp.gmail.com at your service
250-STARTTLS              <-- server offers TLS
250 SMTPUTF8
QUIT                      <-- client skips TLS, never authenticates
221 2.0.0 closing connection
```

**Working trace** (STARTTLS + AUTH):
```
EHLO localhost
250-smtp.gmail.com at your service
250-STARTTLS
250 SMTPUTF8
STARTTLS                  <-- client upgrades to TLS
220 2.0.0 Ready to start TLS
EHLO localhost             <-- re-EHLO over encrypted channel
250-AUTH LOGIN PLAIN XOAUTH2   <-- NOW server offers AUTH
AUTH LOGIN                 <-- client authenticates
535-5.7.8 Username and Password not accepted  <-- bad creds correctly rejected
```

The key difference: with the correct property, you see `STARTTLS` → `EHLO` → `AUTH` → server rejects bad credentials. Without it, you see `EHLO` → `QUIT`.

## Common Jakarta Mail Property Pitfalls

### Property Name Mismatches

| Wrong (Ignored) | Correct | Purpose |
|-----------------|---------|---------|
| `mail.smtp.starttls.enabled` | `mail.smtp.starttls.enable` | Enable STARTTLS |
| `mail.smtp.ssl.enabled` | `mail.smtp.ssl.enable` | Enable implicit SSL |
| `mail.smtp.auth.enabled` | `mail.smtp.auth` | Enable SMTP AUTH |

### STARTTLS vs SSL

| Setting | Port | Behavior |
|---------|------|----------|
| `mail.smtp.starttls.enable=true` | 587 | Starts plaintext, upgrades to TLS |
| `mail.smtp.starttls.required=true` | 587 | Same, but **fails** if TLS unavailable |
| `mail.smtp.ssl.enable=true` | 465 | Connects with TLS immediately |

For Gmail, use port **587 + STARTTLS** (recommended) or port **465 + SSL**.

### `testConnection()` Limitations

`testConnection()` only verifies that a transport connection can be established. It does **not**:

- Send a test email
- Verify the recipient exists
- Check mailbox quotas
- Validate app-specific passwords vs regular passwords

If STARTTLS doesn't activate, the "connection test" degrades to a TCP connectivity check — which will succeed against any reachable SMTP server regardless of credentials.

## Complete Working Configuration

```yaml
spring:
  mail:
    host: smtp.gmail.com
    port: 587
    username: ${MAIL_USERNAME}
    password: ${MAIL_PASSWORD}
    properties:
      mail:
        smtp:
          auth: true
          starttls:
            enable: true        # NOT "enabled"
            required: true      # fail fast if TLS unavailable
          connectiontimeout: 5000
          timeout: 5000
          writetimeout: 5000
    protocol: smtp
```

### Gmail-Specific Setup

Gmail requires an **App Password** (not your regular Google password):

1. Enable 2-Step Verification on your Google account
2. Go to Google Account → Security → App Passwords
3. Generate a password for "Mail"
4. Use that 16-character password as `MAIL_PASSWORD`

Regular Gmail passwords will be rejected with `535-5.7.8 Username and Password not accepted` even if they're correct — Google blocks "less secure app access" by default.

## Key Takeaways

1. **Jakarta Mail ignores unknown properties silently** — no warning, no error
2. **Spring Boot property conventions differ from Jakarta Mail** — `enabled` vs `enable`
3. **`mail.debug=true` is essential** — the SMTP trace reveals everything
4. **`testConnection()` only tests what the protocol allows** — without TLS, there's no AUTH, so there's nothing to test
5. **Always add `starttls.required=true`** — fail fast rather than silently degrading to plaintext
