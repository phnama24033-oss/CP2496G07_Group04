# Payment demo configuration

The demo gateway is disabled unless both settings are present in the
application server process:

- `ANTRAVEL_PAYMENT_DEMO=true`
- `ANTRAVEL_PAYMENT_SECRET=<secret value>`

The equivalent JVM properties are `antravel.payment.demo` and
`antravel.payment.secret`. Environment variables take precedence. Configure
the secret through the deployment environment or a secret manager; never put
it in source control, XHTML, browser JavaScript, or application logs.
Also configure `ANTRAVEL_SYSTEM_USER_ID` (or JVM property
`antravel.systemUserId`) with the ID of the system account used as the actor for
callback audits, invoice issuance, booking-expiry audits, and system
notifications.
Ensure the database has at least one active `TaxRate`; the active row with the
highest `taxRateId` is copied into each newly created CashEntry.

The callback endpoint accepts `POST /payment/callback` form fields `ref`,
`status`, `amount`, `ts`, and `signature`. `ts` is Unix epoch seconds.
`signature` is the lowercase or uppercase hexadecimal HMAC-SHA256 of the UTF-8
string `ref|status|amount|ts`. The amount text must be signed exactly as sent;
the application separately compares its numeric value with the server-side
CashEntry amount.

The local demo buttons create a signed callback on the server and pass it
through the same callback handler. They do not send a real payment or expose
the secret to the browser. The "Mô phỏng treo" action intentionally sends no
callback.

## Operator bookings

The operator booking flow keeps `customerId` empty until the account module
provides a persisted phone-verification indicator. For cash or bank-transfer
receipts, the operator dialog records the server-calculated booking total as a
PAID `CashEntry`, transitions the holding to PENDING, issues the invoice, and
notifies the customer and active accountants in one transaction. Bank-transfer
codes are required; cash receipts use an editable `PT-yyyyMMdd-######`
reference. `reconciledAt` remains null so the income appears in the
accountant's unreconciled list. The dialog does not call an external payment
provider; the demo gateway remains the local test option for customer online
payments.

## Booking hold expiry

`BookingExpiryTimer` runs every five minutes. It expires unpaid holdings after
their deadline, except for online PENDING transactions during the 30-minute
grace period, and sends a single reminder when a holding has less than two
hours left. The expiry worker updates each booking and its audit/notification
records in a separate transaction.
