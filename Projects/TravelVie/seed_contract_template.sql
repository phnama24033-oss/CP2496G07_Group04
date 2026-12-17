-- Seed mẫu hợp đồng mặc định. Chỉ chạy khi chưa có mẫu CONTRACT đang hoạt động.
IF NOT EXISTS (
    SELECT 1 FROM FormTemplate
    WHERE templateType = 'CONTRACT' AND isActive = 1
)
BEGIN
    INSERT INTO FormTemplate
        (templateType, templateName, subject, content, isActive)
    VALUES (
        'CONTRACT',
        N'Hợp đồng đặt tour du lịch',
        N'Hợp đồng đặt tour du lịch',
        N'<article class="contract-a4">
<header style="text-align:center">
  <h1>CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM</h1>
  <p>Độc lập - Tự do - Hạnh phúc</p>
  <h2>HỢP ĐỒNG ĐẶT TOUR DU LỊCH</h2>
  <p><strong>Số hợp đồng:</strong> {{bookingCode}}</p>
  <p><strong>Ngày lập:</strong> {{issueDate}}</p>
</header>
<section>
  <h3>I. THÔNG TIN CÁC BÊN</h3>
  <p><strong>Bên A - Khách hàng:</strong> {{customerName}}</p>
  <p><strong>Số điện thoại:</strong> {{contactPhone}}</p>
  <p><strong>Email:</strong> {{contactEmail}}</p>
  <p><strong>Bên B - An Travel and Events:</strong> đơn vị tổ chức dịch vụ du lịch theo thông tin và giá trị đã xác nhận trên hệ thống.</p>
</section>
<section>
  <h3>II. THÔNG TIN DỊCH VỤ</h3>
  <table style="width:100%;border-collapse:collapse">
    <tr><td style="border:1px solid #333;padding:8px"><strong>Tên tour</strong></td><td style="border:1px solid #333;padding:8px">{{tourName}}</td></tr>
    <tr><td style="border:1px solid #333;padding:8px"><strong>Ngày khởi hành</strong></td><td style="border:1px solid #333;padding:8px">{{startDate}}</td></tr>
    <tr><td style="border:1px solid #333;padding:8px"><strong>Ngày kết thúc</strong></td><td style="border:1px solid #333;padding:8px">{{endDate}}</td></tr>
    <tr><td style="border:1px solid #333;padding:8px"><strong>Điểm gặp</strong></td><td style="border:1px solid #333;padding:8px">{{meetingPoint}}</td></tr>
    <tr><td style="border:1px solid #333;padding:8px"><strong>Số người lớn</strong></td><td style="border:1px solid #333;padding:8px">{{adultCount}}</td></tr>
    <tr><td style="border:1px solid #333;padding:8px"><strong>Số trẻ em</strong></td><td style="border:1px solid #333;padding:8px">{{childCount}}</td></tr>
  </table>
  <h4>Danh sách hành khách</h4>
  {{passengerList}}
</section>
<section>
  <h3>III. GIÁ DỊCH VỤ VÀ THANH TOÁN</h3>
  <p><strong>Tổng giá trị hợp đồng:</strong> {{amount}}</p>
  <p><strong>Số tiền đã thanh toán:</strong> {{paidAmount}}</p>
  <p><strong>Ngày thanh toán:</strong> {{paidDate}}</p>
  <p>Bên A thanh toán đủ theo mức tổng tiền trên hợp đồng. Bên B chỉ xác nhận đơn sau khi hệ thống ghi nhận đủ số tiền.</p>
</section>
<section>
  <h3>IV. BẢO HIỂM</h3>
  <p><strong>Gói bảo hiểm:</strong> {{insuranceName}}</p>
  <p><strong>Phí bảo hiểm:</strong> {{insuranceFee}}</p>
</section>
<section>
  <h3>V. CHÍNH SÁCH HỦY VÀ HOÀN TIỀN</h3>
  {{cancelPolicy}}
  <p>Trường hợp chuyến bị hủy từ phía An Travel and Events, số tiền đã thanh toán được hoàn 100% theo quy định xử lý hoàn tiền của hệ thống.</p>
</section>
<section>
  <h3>VI. QUYỀN VÀ TRÁCH NHIỆM</h3>
  <p>Bên B có trách nhiệm cung cấp dịch vụ đúng chương trình, thông tin chuyến và các dịch vụ đã xác nhận.</p>
  <p>Bên A có trách nhiệm cung cấp thông tin chính xác, tuân thủ lịch trình, hướng dẫn an toàn và thanh toán đúng hạn.</p>
  <p>Mọi thay đổi phải được hai bên thống nhất và ghi nhận trên hệ thống trước giờ khởi hành.</p>
</section>
<section>
  <h3>VII. GIẢI QUYẾT TRANH CHẤP</h3>
  <p>Các bên ưu tiên giải quyết bằng thương lượng trên tinh thần thiện chí. Nếu không đạt được thỏa thuận, tranh chấp được xử lý tại cơ quan có thẩm quyền theo pháp luật Việt Nam.</p>
</section>
<section>
  <h3>VIII. HIỆU LỰC HỢP ĐỒNG</h3>
  <p>Hợp đồng được phát hành dưới dạng điện tử và có hiệu lực sau khi đơn được xác nhận thanh toán đủ.</p>
  <table style="width:100%;margin-top:32px;text-align:center">
    <tr>
      <td><strong>ĐẠI DIỆN BÊN A</strong><br/><br/><br/>{{customerName}}</td>
      <td><strong>ĐẠI DIỆN BÊN B</strong><br/><br/><br/>An Travel and Events</td>
    </tr>
  </table>
</section>
</article>',
        1
    );
END;
