# VNPay sandbox configuration

## Cấu hình nhanh trên Windows + GlassFish

GlassFish hiện phục vụ ứng dụng tại context root `/TravelVie-war`, với cổng
mặc định `8080`; địa chỉ local là `http://localhost:8080/TravelVie-war`.
`glassfish-web.xml` khai báo `/TravelVie`, nên kiểm tra lại context root sau
mỗi lần deploy và dùng đường dẫn đang thực sự truy cập được.

1. Đăng ký tài khoản tại VNPay Sandbox để lấy `TmnCode` và `HashSecret`.
2. Cấu hình các biến môi trường dưới đây trên máy chạy GlassFish. Có thể đặt
   trong **Windows Environment Variables**, hoặc nhập riêng từng giá trị
   trong PowerShell trước khi khởi động NetBeans/GlassFish. Cách PowerShell
   dưới đây không ghi `HashSecret` vào lịch sử lệnh:

   ```powershell
   $env:ANTRAVEL_VNPAY_TMN_CODE = Read-Host "VNPay Sandbox TmnCode"
   $secureSecret = Read-Host "VNPay Sandbox HashSecret" -AsSecureString
   $secretPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureSecret)
   try {
       $env:ANTRAVEL_VNPAY_SECRET =
           [Runtime.InteropServices.Marshal]::PtrToStringBSTR($secretPointer)
   } finally {
       [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($secretPointer)
   }
   $env:ANTRAVEL_VNPAY_RETURN_URL =
       Read-Host "Return URL (public HTTPS/tunnel, or local if Sandbox allows)"
   $env:ANTRAVEL_SYSTEM_USER_ID = Read-Host "Verified system-user ID"
   ```

   Nhập mỗi giá trị tại prompt tương ứng; không dán nhiều giá trị nối tiếp vào
   cùng một lệnh và không để nguyên placeholder. Dùng URL công khai thực tế,
   không dùng chuỗi `<public-host>`. Không ghi secret vào file mã nguồn hoặc
   commit. Các lệnh `$env:` chỉ đặt biến trong tiến trình PowerShell hiện tại:
   khởi động NetBeans/GlassFish từ cửa sổ đó. Nếu GlassFish đang chạy, hãy
   khởi động lại để tiến trình Java nhận biến môi trường mới.
3. Trong cấu hình merchant VNPay Sandbox, đặt IPN URL thành
   `https://<public-host>/TravelVie-war/payment/vnpay-ipn`. VNPay phải truy cập
   được URL này. Khi phát triển local, dùng HTTPS tunnel trỏ về cổng GlassFish
   (ví dụ `8080`); `localhost` không dùng được làm IPN URL. Nếu chưa có
   hostname công khai, chỉ có thể thử browser return bằng URL local ở trên nếu
   Sandbox chấp nhận; IPN và kiểm thử end-to-end phải đợi đến khi có HTTPS
   tunnel/domain. Nếu dùng tunnel, hãy dùng cùng hostname tunnel cho return URL
   và IPN URL. Return URL local
   có thể là `http://localhost:8080/TravelVie-war/payment/vnpay-return` nếu tài
   khoản sandbox chấp nhận; trình duyệt thanh toán phải chạy trên cùng máy.
4. Cấu hình vé QR:

   ```powershell
   $env:ANTRAVEL_TICKET_SECRET = "<secret-ngau-nhien-it-nhat-32-byte>"
   $env:ANTRAVEL_PUBLIC_BASE_URL = "https://<public-host>/TravelVie-war"
   ```

   Có thể tạo secret ngẫu nhiên 32 byte bằng PowerShell:

   ```powershell
   $bytes = New-Object byte[] 32
   $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
   $rng.GetBytes($bytes)
   [Convert]::ToBase64String($bytes)
   $rng.Dispose()
   ```

   Dùng chuỗi kết quả làm `ANTRAVEL_TICKET_SECRET`. Không dùng lại VNPay
   `HashSecret`. Khi chạy local không có tunnel, có thể đặt base URL là
   `http://localhost:8080/TravelVie-war`; URL này chỉ truy cập được từ chính máy
   đó. Để quét QR từ điện thoại hoặc mạng bên ngoài, cần URL HTTPS công khai.
5. Khởi động lại GlassFish/ứng dụng. Chọn VNPay ở trang thanh toán để thử;
   sau khi thanh toán sandbox thành công, kết quả phải chuyển sang `PAID` và
   vé QR xuất hiện trong tài khoản khách hàng.

VNPay checkout mặc định dùng endpoint TEST trong thông tin merchant:
`https://sandbox.vnpaytest.vn/paymentv2/vpcpay.html`. Chỉ đặt
`ANTRAVEL_VNPAY_PAY_URL` khi cần đổi endpoint; không dùng chung `TmnCode` hoặc
`HashSecret` giữa sandbox và production. Biến môi trường phải có trong chính
tiến trình GlassFish, không chỉ trong terminal khác mở sau khi server đã chạy.

VNPay checkout is disabled unless the following values are present in the
application server process:

- `ANTRAVEL_VNPAY_TMN_CODE=<TmnCode>`
- `ANTRAVEL_VNPAY_SECRET=<HashSecret>`
- `ANTRAVEL_VNPAY_RETURN_URL=https://<public-host>/<context-root>/payment/vnpay-return`

Equivalent JVM properties are `antravel.vnpay.tmnCode`,
`antravel.vnpay.secret`, and `antravel.vnpay.returnUrl`. Environment variables
take precedence. The payment URL defaults to the VNPay sandbox URL; override it
with `ANTRAVEL_VNPAY_PAY_URL` or `antravel.vnpay.payUrl` when changing
environments. Keep the secret in the deployment environment or a secret
manager, never in source control or browser code.

Configure VNPay's IPN URL as
`https://<public-host>/<context-root>/payment/vnpay-ipn`. The IPN URL must be
reachable by VNPay; localhost works only for the browser return, not the
server-to-server IPN. Use HTTPS for any public deployment. The `TmnCode`,
secret, return URL, and IPN URL must belong to the same VNPay environment.
Also configure `ANTRAVEL_SYSTEM_USER_ID` (or JVM property
`antravel.systemUserId`) with an existing system account ID for callback
audits, invoices, and notifications. Every new payment also copies the active
tax rate into its `CashEntry`, so the database must contain an active `TaxRate`
row whose `rate` is not null.

## VNPay sandbox preflight

Complete these checks before starting a sandbox payment. Do not paste merchant
secrets, database passwords, or full environment-variable values into tickets,
logs, or source control.

1. In the same SQL Server database used by the GlassFish datasource
   `jdbc/CP2596G07/G4`, verify the configured system account and active tax
   rate. Replace `<system-user-id>` with the value intended for
   `ANTRAVEL_SYSTEM_USER_ID`:

   ```sql
   SELECT userId, roleName, status
   FROM UserAccount
   WHERE userId = <system-user-id>;

   SELECT TOP (1) taxRateId, taxName, rate, isActive
   FROM TaxRate
   WHERE isActive = 1 AND rate IS NOT NULL
   ORDER BY taxRateId DESC;
   ```

   The first query must return exactly the intended system account. The second
   must return a row. The application uses the active row with the greatest
   `taxRateId`. Configure the returned account ID as `ANTRAVEL_SYSTEM_USER_ID`
   (or `antravel.systemUserId`). A missing account prevents callback processing;
   a missing tax row prevents creation of a new payment.
2. Confirm these values are available to the GlassFish process:

   - `ANTRAVEL_VNPAY_TMN_CODE`: Sandbox merchant `TmnCode`.
   - `ANTRAVEL_VNPAY_SECRET`: matching Sandbox `HashSecret`.
   - `ANTRAVEL_VNPAY_RETURN_URL`: exact public return URL, ending in
     `/TravelVie-war/payment/vnpay-return`.
   - `ANTRAVEL_SYSTEM_USER_ID`: the existing account ID verified above.

   For a local development instance launched from PowerShell, set the values
   in that PowerShell process before starting NetBeans/GlassFish from it. This
   check reports only whether required variables are present, not their values:

   ```powershell
   $required = @(
       "ANTRAVEL_VNPAY_TMN_CODE",
       "ANTRAVEL_VNPAY_SECRET",
       "ANTRAVEL_VNPAY_RETURN_URL",
       "ANTRAVEL_SYSTEM_USER_ID"
   )
   $missing = @($required | Where-Object {
       [string]::IsNullOrWhiteSpace(
           [Environment]::GetEnvironmentVariable($_, "Process"))
   })
   if ($missing.Count -gt 0) {
       Write-Error ("Missing from this process: " + ($missing -join ", "))
       exit 1
   } else {
       Write-Host "Required variables are present; values were not displayed."
   }
   ```

   This checks the current PowerShell process only. GlassFish must be started
   by that process (or by NetBeans started from it) to inherit these values.
   For an already-running server, restart it after configuring its environment.
   If GlassFish runs as a Windows service, configure the service's environment
   securely and restart the service; changing a separate terminal does not
   change the service process. After restart, sign in and confirm VNPay is
   available on the payment page. That confirms the merchant code, secret, and
   return URL were loaded; it does not verify the system-account or tax-rate
   database checks above.
3. In the VNPay **Sandbox merchant portal**, verify the configured IPN URL is
   exactly
   `https://<public-host>/TravelVie-war/payment/vnpay-ipn`. The host must be
   reachable from the public internet over HTTPS, and the merchant code,
   secret, return URL, and IPN URL must all belong to the same Sandbox
   environment. `localhost` is not reachable by VNPay; use a public HTTPS
   tunnel for local testing and use its same hostname in both URLs. Do not
   start a payment until the portal's saved IPN URL has been checked.
4. Use the sandbox checkout for an end-to-end test. Confirm the browser returns
   to the application, the IPN is received, and the transaction changes from
   pending to paid/failed as appropriate. A reachable return page alone is not
   proof that VNPay can reach the IPN endpoint.

The payment page can show VNPay as available when the three VNPay settings are
present even if `ANTRAVEL_SYSTEM_USER_ID` or the active `TaxRate` is missing.
Complete the database checks above as well; do not use the enabled option as
the sole readiness check.

## Booking QR ticket

To show one QR ticket per paid booking, configure:

- `ANTRAVEL_TICKET_SECRET=<random secret of at least 32 bytes>`
- `ANTRAVEL_PUBLIC_BASE_URL=https://<public-host>/<context-root>`

The equivalent JVM properties are `antravel.ticket.secret` and
`antravel.public.baseUrl`. Use a ticket secret separate from the VNPay
`HashSecret`. The public base URL must be the canonical application URL and
must be reachable by staff scanning the QR.

The QR contains a signed verification URL, not passenger details. Scanning it
only confirms that the booking has a paid transaction and is still `PENDING`
or `CONFIRMED`; it does not check in passengers. Customers can reopen the QR
from their paid transaction history. The image is generated locally with the
ZXing Core library; its Apache license is included in `libs/zxing-LICENSE.txt`.

The application calculates the amount from the booking stored in the
database, creates a pending `CashEntry`, and signs the sorted VNPay parameters
with HMAC-SHA512. Both the browser return and IPN validate the signature,
merchant code, transaction reference, and amount before changing payment
state. The callback is idempotent. On successful payment, the existing
workflow changes the booking from `HOLDING` to `PENDING`, issues its invoice,
and writes the existing audit and notification records.

The project creates one QR ticket after payment and displays it in the
customer's paid transaction history. If ticket settings are missing or
invalid, ticket display remains disabled without affecting payment processing.

## Payment demo configuration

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
