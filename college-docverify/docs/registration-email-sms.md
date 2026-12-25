# Registration and settings: real email (SMTP) and SMS

The Core API already has real adapters. Without settings it only writes `[DEV NOTIFIER]` lines to
the log (dev/test). The `prod` profile refuses to start without email and SMS settings.

| What | Adapter | Code |
|---|---|---|
| Email | SMTP (`SmtpEmailSender`, Jakarta Mail) | real |
| SMS | HTTP JSON gateway (`HttpSmsSender`) | real, needs a gateway that accepts our JSON |

## 1. Email (free option: Brevo SMTP)

Brevo has a free plan with up to 300 emails per day and an SMTP relay:
<https://www.brevo.com/free-smtp-server/>. Setup help:
<https://help.brevo.com/hc/en-us/articles/7924908994450-Send-transactional-emails-using-Brevo-SMTP>.

1. Create a Brevo account with the college email. Verify the sender address or domain
   (for example `no-reply@college.example`).
2. In Brevo, open SMTP and API settings and create an **SMTP key** (not the API key).
   Host `smtp-relay.brevo.com`, port `587`, STARTTLS on. The SMTP username is shown next to
   the SMTP key.
3. Set these values (environment, `.env` next to `infra/docker-compose.yml`, or a secret store):

| Env | Example |
|---|---|
| `EMAIL_ENABLED` | `true` |
| `SMTP_HOST` | `smtp-relay.brevo.com` |
| `SMTP_PORT` | `587` |
| `SMTP_USERNAME` | your Brevo SMTP login |
| `SMTP_PASSWORD` | your Brevo SMTP key |
| `SMTP_STARTTLS` | `true` |
| `EMAIL_FROM` | verified sender, for example `no-reply@college.example` |

Gmail SMTP (`smtp.gmail.com`, port 587, STARTTLS, an app password) also works for small volume,
but Google offers app passwords only when 2-Step Verification is on and does not promise a
transactional quota: <https://support.google.com/accounts/answer/185833>.

## 2. SMS (India: DLT first, then a gateway)

Every commercial sender in India needs **DLT** registration (entity, sender header, message
templates). Without DLT approval, telecom operators block the SMS.

Decision: keep the generic JSON gateway only. No provider-specific SMS adapter and no paid SMS
service is added. Point `SMS_GATEWAY_URL` at a relay that accepts our JSON body (below) and
handles DLT and the provider call.

Options for later, only with your approval (not wired):

| Provider | Notes | Request shape |
|---|---|---|
| Fast2SMS | Free API key and a small trial credit; DLT route | `GET https://www.fast2sms.com/dev/bulkV2?route=dlt&sender_id=..&message=..&numbers=..` with `Authorization: <key>` |
| SMSLocal | Signup credit; DLT template ID in the request | `GET https://app.smslocal.in/api/smsapi?key=..&route=..&sender=..&number=91..&sms=..&templateid=..` |
| MSG91 | Paid per SMS (published from about ₹0.25); DLT templates | POST with auth key, sender, route, template ID |

Sources: <https://www.fast2sms.com/api-sms>, <https://www.smslocal.in/developer/http-api>,
<https://docs.msg91.com/overview>, <https://msg91.com/help/dlt-registration-in-india/dlt-process>.

Today `HttpSmsSender` posts JSON to `SMS_GATEWAY_URL` with an optional bearer key:

```json
{"sender": "COLLEGE", "to": "919xxxxxxxxx", "template": "LOGIN_OTP", "params": {"code": "123456", "validMinutes": "5"}}
```

The receiving gateway (a small free self-hosted relay, or the provider if it accepts this JSON)
must map `template` to the DLT-approved text. Settings:

| Env | Meaning |
|---|---|
| `SMS_GATEWAY_URL` | non-empty: post JSON to this URL; empty: log only |
| `SMS_API_KEY` | optional `Authorization: Bearer <key>` |
| `SMS_SENDER` | sender id (default `COLLEGE`) |

Email is used first for applicant notices; SMS is the fallback when the applicant has no email.

## 3. Test

- Dev, with settings set: request a login OTP (`POST /api/v1/auth/otp-requests`) and check the
  inbox or SMS. `GET /api/v1/notifications` (admin/auditor) shows SENT or FAILED rows with the
  error text.
- `docker compose --profile full` passes these variables to `core-api` from your shell or an
  `.env` file in `infra/`. Keep secrets out of git.
