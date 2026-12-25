# ADR 0003: Review queue, decisions, outbox and notifications

Status: accepted (Phase 2 slice). Source: sections 2, 4, 6, 7 and 8 of the architecture document.

## What was added

- `review` module: `decisions` table, review queue with priority, assignment, human decisions
  (approve, request correction, reject), decision history. AI findings are advice only; the
  decision endpoints accept staff roles only and always need a reason.
- `notification` module: `outbox_events` and `notifications` tables, an outbox listener that
  writes domain events in the same transaction as the change, a scheduled dispatcher with retry,
  and email / SMS adapters behind two small ports (`EmailSender`, `SmsSender`).
- `admission`: `ApplicationWorkflow` owns status moves after submission and assignment;
  `applications` has `assigned_reviewer_id`, `assigned_at` and `correction_deadline`.
- `identity`: `UserDirectory` gives contact details and validates a reviewer (active VERIFIER or
  ADMISSION_OFFICER) without exposing passwords or TOTP secrets.
- `V6__review_notification_outbox.sql`: new columns and tables.

## Endpoints

| Method | Path | Who |
|---|---|---|
| GET | `/api/v1/review-queue?assignee=me\|unassigned\|<id>&status=...` | verifier, admission officer |
| POST | `/api/v1/applications/{id}/assignments` | verifier (self only), admission officer (any reviewer) |
| POST | `/api/v1/applications/{id}/decisions` | admission officer: APPROVE, REQUEST_CORRECTION, REJECT; verifier: REQUEST_CORRECTION only |
| GET | `/api/v1/applications/{id}/decisions` | applicant owner, verifier, admission officer |
| GET | `/api/v1/notifications` | admin, auditor |

Decision body: `{outcome, reason, correctionDeadline}`. `reason` is required. `correctionDeadline`
(ISO-8601 instant, in the future) is required for `REQUEST_CORRECTION`; otherwise 422.

## Status moves after submission

```
submit                 SUBMITTED -> PROCESSING   (validation pipeline, after commit)
first AI result        PROCESSING -> UNDER_REVIEW (a decided case is never moved)
decision               APPROVED | CORRECTION_REQUESTED | REJECTED
applicant resubmits    CORRECTION_REQUESTED -> SUBMITTED (deadline and assignee are cleared)
```

`Application.decide` walks PROCESSING -> UNDER_REVIEW first through the single state machine in
`ApplicationStatus`, so a decision on a PROCESSING case is still legal and still audited.

## Outbox and notifications

- `ApplicationSubmittedEvent` and `DecisionRecordedEvent` are turned into `outbox_events` rows by a
  synchronous `@EventListener`; it runs inside the publishing transaction, so the row commits with
  the change (or rolls back with it).
- `OutboxDispatcher` polls every 2 s (configurable). For each event it picks email or SMS from the
  applicant's contact, builds the template (`APPLICATION_SUBMITTED`, `CORRECTION_REQUESTED`,
  `APPLICATION_APPROVED`, `APPLICATION_REJECTED`) and sends it. A failure increments attempts and
  retries with a growing wait, up to 5 attempts, then marks the event FAILED.
- Every send writes a `notifications` row (channel, template, recipient, status, JSON params,
  error). Login OTPs are not stored in that table.
- Correction notices include the reason and the deadline; the deadline is also on the
  application (`correctionDeadline`).

## Adapters and configuration

| Setting | Env | Effect |
|---|---|---|
| `docverify.notification.email.enabled` | `EMAIL_ENABLED` | true: send by SMTP (`SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_STARTTLS`, `EMAIL_FROM`); false: log only |
| `docverify.notification.sms.gateway-url` | `SMS_GATEWAY_URL` | non-empty: POST `{sender,to,template,params}` to this gateway with optional `SMS_API_KEY`; empty: log only |
| `docverify.notification.outbox-poll-interval-ms` | `OUTBOX_POLL_INTERVAL_MS` | poll interval (default 2000) |
| `docverify.notification.outbox-max-attempts` | - | retry limit (default 5) |

The console adapters are refused under the `prod` profile: production must set SMTP and SMS
settings or the application will not start.

## Choices and limits

- Queue candidates are loaded and sorted in the application layer by open HIGH findings, then
  open findings, then oldest submission. This is fine for a college queue; move the sort into SQL
  when the table grows.
- The dispatcher is single-instance friendly (status + next_attempt_at). For several API
  containers use `SELECT ... FOR UPDATE SKIP LOCKED` or a queue.
- Correction deadlines are stored and sent to the applicant, but nothing auto-rejects or closes an
  application when the deadline passes. A reviewer still decides by hand.
