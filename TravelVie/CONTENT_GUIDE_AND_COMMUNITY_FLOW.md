# Phân tích luồng Cẩm nang, Cộng đồng và đánh giá

Tài liệu bổ sung cho [WORKFLOW_AND_PROMPT_FILE_MAP.md](WORKFLOW_AND_PROMPT_FILE_MAP.md). Nội dung ghi lại luồng đang có trong source, phân biệt rõ Cẩm nang với bài đăng Cộng đồng và nêu các phần còn thiếu so với yêu cầu nghiệp vụ.

## 1. Kiến trúc chung

Ứng dụng dùng Jakarta Faces/Facelets cho giao diện, CDI backing bean `@Named @ViewScoped` nhận thao tác trên trang, EJB `@Stateless` xử lý nghiệp vụ và JPA entity lưu dữ liệu.

```text
Trang XHTML
    -> Controller (nhận tham số, giữ trạng thái trang, gọi service)
        -> Service (kiểm tra quyền/điều kiện, đọc và ghi dữ liệu)
            -> Entity / CSDL
```

Controller hỗ trợ giao diện, không thay thế kiểm tra quyền trong service. Các URL công khai của Cẩm nang và Cộng đồng được khai báo trong `AuthFilter`; các trang quản lý vẫn qua kiểm tra vai trò.

## 2. Cẩm nang du lịch

### Vai trò và trạng thái

- Màn hình quản lý Cẩm nang là `NT_DSBaiViet.xhtml`, được phân quyền cho ADMIN, OPERATOR và GUIDE trong `RoleAccess`.
- Bài cẩm nang lưu bằng entity `Article`, phân biệt rõ với Cộng đồng bằng `articleType = GUIDE`. Tác giả hợp lệ là OPERATOR, GUIDE hoặc ADMIN; GUIDE mặc định xem bài của mình và gửi bài qua quy trình duyệt.
- Trạng thái soạn và duyệt: `DRAFT` → `PENDING` → `APPROVED`; nếu không đạt, bài chuyển `REJECTED` kèm lý do. Bài đã duyệt và bài mang trạng thái tương thích `PUBLISHED` được truy vấn công khai.
- Cẩm nang công khai lấy danh sách và bài chi tiết từ `ArticleService`; dữ liệu liên quan tour lấy từ `ArticleTour`, còn gói sự kiện đã duyệt/công khai lấy qua `ArticlePackage`.

### Luồng soạn và duyệt

1. Tác giả tạo bản nháp, nhập tiêu đề/nội dung, tải ảnh và gắn tour đang đủ điều kiện. OPERATOR/ADMIN có thể gắn thêm các `EventPackage` đã duyệt và công khai; không dùng `EventPlan` nội bộ làm dữ liệu quảng bá.
2. Khi lưu, `ArticleController.actionSave()` gọi `ArticleService.saveArticle(...)`, sau đó ghi liên kết tour và gói sự kiện qua `ArticleTour`/`ArticlePackage`.
3. Tác giả gửi duyệt; service chỉ nhận bài của đúng tác giả ở trạng thái `DRAFT` hoặc `REJECTED`, chuyển sang `PENDING`.
4. Admin mở hàng chờ, xem nội dung/ảnh/tour gắn kèm rồi duyệt hoặc từ chối. Từ chối bắt buộc có lý do. Bộ lọc từ cấm có thể tự chuyển bài duyệt sang `REJECTED`.
5. Bài đã duyệt xuất hiện trong Cẩm nang công khai. Người đọc mở chi tiết, xem ảnh/nội dung/video slideshow WebM, tour và gói sự kiện liên quan, FAQ, lượt xem và gửi nhận xét/đánh giá bài. Gói sự kiện dẫn tới `NT_GoiSuKien?packageId=...` để xem chi tiết và gửi yêu cầu tư vấn.

### Công cụ nội dung/video quảng bá

- `ArticleController.generatePromoDraft()` tạo nội dung theo mẫu thuần Java từ Tour, gói sự kiện công khai đã gắn, nhóm độc giả, giọng văn và điểm nổi bật do Điều hành nhập. Không gọi AI, không gửi dữ liệu ra dịch vụ ngoài và không tự xuất bản; tác giả vẫn kiểm tra/chỉnh sửa rồi lưu nháp hoặc gửi duyệt.
- Ảnh được tải lên/sắp xếp để dùng trong bài và slideshow; hệ thống không tự nhận diện nội dung ảnh hay tự tạo chú thích riêng cho từng ảnh. Chú thích cần được tác giả cung cấp trong nội dung bài.
- `article-promo-video.js` tạo slideshow WebM ngay trên trình duyệt từ tối đa 12 ảnh; `ArticleVideoServlet` giới hạn upload ở 25 MB. Tệp được lưu ngoài CSDL vào thư mục `%USERPROFILE%\\TravelVie\\article-videos` của tài khoản chạy GlassFish, hoặc thư mục JVM property `travelvie.article.videos.dir`; cần cấu hình lưu trữ/backup thư mục này khi triển khai.
- Marker video được lưu trong nội dung `Article`, không cần migration mới. Trình duyệt cần hỗ trợ `MediaRecorder`, `canvas.captureStream()` và WebM; slideshow hiện không có nhạc/lời đọc.

### Luồng trang công khai

- `NT_CamNang.xhtml` dùng layout công khai hoặc layout đăng nhập, không dùng layout feed Cộng đồng. Danh sách là các thẻ cẩm nang; trang chi tiết hiển thị breadcrumb, nội dung/video, tour và gói sự kiện công khai liên quan, FAQ, bình luận và đánh giá.
- `PublicArticleController.init()` nạp bài đã xuất bản và FAQ đang hoạt động. Khi có `articleId`, controller kiểm tra bài thuộc danh sách công khai, ghi lượt xem tối đa một lần mỗi session, rồi nạp ảnh, đoạn nội dung, bình luận, ảnh bình luận, tour liên quan và đánh giá hiện tại.
- `Đặt ngay` trên tour gắn với bài gọi `ArticleService.countClick(...)` rồi điều hướng sang luồng đặt tour; service cần xác nhận tour còn đủ điều kiện.

## 3. Cộng đồng

### Tách biệt nghiệp vụ dù dùng chung bảng Article

Cẩm nang và Cộng đồng cùng dùng entity/bảng `Article`, nhưng được phân loại bằng vai trò của tác giả và xử lý qua hai service khác nhau:

| Loại nội dung | Vai trò tác giả trong truy vấn | Service chính | Trang |
|---|---|---|---|
| Cẩm nang (`articleType=GUIDE`) | OPERATOR, GUIDE, ADMIN | `ArticleServiceImpl` | `NT_DSBaiViet.xhtml`, `NT_CamNang.xhtml` |
| Cộng đồng (`articleType=COMMUNITY`) | CUSTOMER, GUIDE, OPERATOR | `CommunityPostServiceImpl` | `NT_QLBaiCongDong.xhtml`, `NT_CongDong.xhtml` |

Không nên gộp hai luồng thành một quy trình trạng thái duyệt: Cẩm nang có hàng chờ biên tập; bài Cộng đồng hiện được xuất bản trực tiếp sau khi qua kiểm tra nội dung. Loại bài được lưu trên bản ghi, không suy ra từ vai trò tác giả, vì GUIDE có thể đăng ở cả hai nơi.

### Luồng đăng bài

1. CUSTOMER, GUIDE hoặc OPERATOR chọn đăng bài từ trang Cộng đồng hoặc trang quản lý bài cá nhân.
2. `CommunityPostController` nhận nội dung, ảnh và thao tác chỉnh sửa; ảnh được kiểm giới hạn 5 ảnh/bài, 5 MB/ảnh và lưu bằng `ArticleImageServlet`.
3. Với OPERATOR, composer cho chọn tour còn mở bán và gói sự kiện đã duyệt/công khai. Liên kết tour lưu trong `ArticleTour`; liên kết gói lưu trong `ArticlePackage`. Cộng đồng không truy vấn `ArticleEvent`.
4. `CommunityPostServiceImpl.savePost(...)` xác thực tài khoản đang hoạt động, quyền tác giả, nội dung không rỗng/tối đa 20.000 ký tự và từ cấm. Chỉ bài `COMMUNITY` do OPERATOR tạo mới được gắn tour.
5. Service sinh tiêu đề từ nội dung, đặt trạng thái `APPROVED` và ghi bài. Bài xuất hiện ngay trên feed công khai; tour được trình bày thành thẻ có thông tin giá/thời lượng.
6. Khách hàng chọn **Xem tour** để mở chi tiết hoặc **Đặt ngay** để vào wizard `/BK_DatTour` từ bài. Trước khi chuyển trang, service xác nhận bài đang công khai, tour còn được gắn và vẫn có chuyến mở bán/còn chỗ; lượt bấm được ghi vào `ArticleTour`.
7. Tác giả chỉ sửa bài của mình; có thể ẩn/khôi phục bài. Admin có thể quản lý bài Cộng đồng qua danh sách quản trị.

### Luồng đọc, tương tác và bình luận

1. `findPublished()` chỉ lấy bài `COMMUNITY` có tác giả CUSTOMER/GUIDE/OPERATOR đang hoạt động và trạng thái `APPROVED` hoặc `PUBLISHED`.
2. Khi mở `postId`, controller xác thực bài công khai, tăng lượt xem một lần mỗi session và nạp bình luận.
3. Người dùng đã đăng nhập có thể thả tim; thao tác đi qua `ReactionController` và `ReactionServiceImpl`, chống lặp theo cặp người dùng/bài viết.
4. Bình luận Cộng đồng yêu cầu đăng nhập và không cho điểm sao. CommentService kiểm duyệt từ cấm; nội dung bị gắn cờ chuyển `FLAGGED`, bình luận hợp lệ là `VISIBLE`.

## 4. Bình luận, FAQ và ảnh

- Entity `ArticleComment` dùng chung cho bình luận/đánh giá bài cẩm nang và bình luận Cộng đồng. `parentId` biểu diễn trả lời; `rating` chỉ dùng cho đánh giá cẩm nang.
- Với Cẩm nang, khách chưa đăng nhập có thể gửi bình luận chữ; đăng nhập mới có thể chấm 1–5 sao và đính kèm ảnh. Service giới hạn nội dung 3–1.000 ký tự và mỗi lượt gửi tối đa 3 ảnh, 5 MB/ảnh.
- Ảnh bình luận được giữ trạng thái chờ duyệt. Admin/Operator xem và duyệt hoặc từ chối tại trang kiểm duyệt ảnh; ảnh chỉ được công khai sau khi duyệt.
- FAQ có trạng thái bật/tắt và danh sách từ khóa. `FaqServiceImpl.matchQuestion()` chuẩn hóa dấu/chữ thường, tính điểm theo độ dài từ khóa khớp và chọn FAQ khớp tốt nhất.
- `CommentServiceImpl.addComment()` chỉ thêm câu trả lời tự động khi bình luận gốc thuộc bài không phải Cộng đồng và khớp FAQ đang hoạt động. Bài Cộng đồng không nhận tự động trả lời FAQ.
- Nội dung bị từ lọc gắn cờ thay vì đưa ra công khai. Thông báo cho tác giả/Admin được ghi qua `Notification`.

## 5. Đánh giá dịch vụ sau tour — luồng riêng

Đánh giá dịch vụ sau tour là `TourReview`, không phải đánh giá sao cho bài Cẩm nang:

1. Khi chuyến được đánh dấu hoàn thành, `DepartureStateWorker` gọi `ReviewService.remindReviews(departureId)`.
2. Service tạo `Notification` nhắc các khách có booking đã xác nhận, chưa đánh giá; tránh tạo thông báo lặp cho cùng chuyến/khách.
3. Khách mở lịch sử đặt tour (`BK_LichSu.xhtml`) và gửi đánh giá gắn với booking.
4. `ReviewServiceImpl.submitReview()` kiểm tra chủ booking, trạng thái booking/chuyến đã hoàn tất và chưa có review trước đó; bắt buộc chấm 1–5 cho phương tiện, khách sạn, chương trình, hướng dẫn viên và giá.
5. Từ cấm khiến review sang `FLAGGED` và chờ Admin xử lý; review hợp lệ ở `VISIBLE`.

Luồng hiện ghi thông báo trong ứng dụng (`Notification`). Cần kiểm tra cấu hình/hạ tầng riêng trước khi xem đây là push notification tới thiết bị hoặc email.

## 6. Bản đồ file theo luồng

| Mục đích | File chính |
|---|---|
| Điều hướng công khai, trạng thái mục đang chọn | [UI_TopNav.xhtml](TravelVie-war/web/WEB-INF/templates/UI_TopNav.xhtml), [public_layout.xhtml](TravelVie-war/web/WEB-INF/templates/public_layout.xhtml) |
| Phân quyền URL, điều hướng sau đăng nhập | [RoleAccess.java](TravelVie-war/src/java/com/antravel/common/RoleAccess.java), [AuthFilter.java](TravelVie-war/src/java/com/antravel/account/servlet/AuthFilter.java), [AccountController.java](TravelVie-war/src/java/com/antravel/account/controller/AccountController.java), [GoogleLoginServlet.java](TravelVie-war/src/java/com/antravel/account/servlet/GoogleLoginServlet.java) |
| Cẩm nang công khai | [NT_CamNang.xhtml](TravelVie-war/web/NT_CamNang.xhtml), [public-guides.css](TravelVie-war/web/resources/css/public-guides.css), [PublicArticleController.java](TravelVie-war/src/java/com/antravel/content/controller/PublicArticleController.java) |
| Soạn/duyệt cẩm nang, gắn tour/gói sự kiện, tạo nội dung mẫu/video | [NT_DSBaiViet.xhtml](TravelVie-war/web/NT_DSBaiViet.xhtml), [ArticleController.java](TravelVie-war/src/java/com/antravel/content/controller/ArticleController.java), [ArticleService.java](TravelVie-ejb/src/java/com/antravel/content/service/ArticleService.java), [ArticleServiceImpl.java](TravelVie-ejb/src/java/com/antravel/content/service/ArticleServiceImpl.java), [article-promo-video.js](TravelVie-war/web/resources/js/article-promo-video.js), [ArticleVideoServlet.java](TravelVie-war/src/java/com/antravel/content/servlet/ArticleVideoServlet.java) |
| Hiển thị cẩm nang/gói sự kiện/video cho khách | [NT_CamNang.xhtml](TravelVie-war/web/NT_CamNang.xhtml), [PublicArticleController.java](TravelVie-war/src/java/com/antravel/content/controller/PublicArticleController.java), [EventPackageRequestServiceImpl.java](TravelVie-ejb/src/java/com/antravel/event/service/EventPackageRequestServiceImpl.java), [NT_GoiSuKien.xhtml](TravelVie-war/web/NT_GoiSuKien.xhtml) |
| Feed và quản lý Cộng đồng | [NT_CongDong.xhtml](TravelVie-war/web/NT_CongDong.xhtml), [NT_QLBaiCongDong.xhtml](TravelVie-war/web/NT_QLBaiCongDong.xhtml), [public-community.css](TravelVie-war/web/resources/css/public-community.css), [community-management.css](TravelVie-war/web/resources/css/community-management.css), [CommunityPostController.java](TravelVie-war/src/java/com/antravel/content/controller/CommunityPostController.java), [CommunityPostServiceImpl.java](TravelVie-ejb/src/java/com/antravel/content/service/CommunityPostServiceImpl.java) |
| Entity và quan hệ nội dung | [Article.java](TravelVie-ejb/src/java/com/antravel/entity/Article.java), [ArticleTour.java](TravelVie-ejb/src/java/com/antravel/entity/ArticleTour.java), [ArticleComment.java](TravelVie-ejb/src/java/com/antravel/entity/ArticleComment.java), [ArticleCommentImage.java](TravelVie-ejb/src/java/com/antravel/entity/ArticleCommentImage.java), [Faq.java](TravelVie-ejb/src/java/com/antravel/entity/Faq.java) |
| Migration tách loại bài | [add_article_type.sql](add_article_type.sql), [DATABASE_SETUP.md](DATABASE_SETUP.md) |
| FAQ, lọc nội dung, bình luận, ảnh | [FaqController.java](TravelVie-war/src/java/com/antravel/content/controller/FaqController.java), [FaqServiceImpl.java](TravelVie-ejb/src/java/com/antravel/content/service/FaqServiceImpl.java), [CommentServiceImpl.java](TravelVie-ejb/src/java/com/antravel/content/service/CommentServiceImpl.java), [CommentImageReviewController.java](TravelVie-war/src/java/com/antravel/content/controller/CommentImageReviewController.java), [NT_AnhBinhLuan.xhtml](TravelVie-war/web/NT_AnhBinhLuan.xhtml) |
| Tim và lượt tương tác | [ReactionController.java](TravelVie-war/src/java/com/antravel/content/controller/ReactionController.java), [ReactionServiceImpl.java](TravelVie-ejb/src/java/com/antravel/content/service/ReactionServiceImpl.java) |
| Đánh giá dịch vụ sau tour | [BK_LichSu.xhtml](TravelVie-war/web/BK_LichSu.xhtml), [ReviewController.java](TravelVie-war/src/java/com/antravel/content/controller/ReviewController.java), [ReviewServiceImpl.java](TravelVie-ejb/src/java/com/antravel/content/service/ReviewServiceImpl.java), [DepartureStateWorker.java](TravelVie-ejb/src/java/com/antravel/tour/service/DepartureStateWorker.java), [TourReview.java](TravelVie-ejb/src/java/com/antravel/entity/TourReview.java) |

## 7. Các điểm cần lưu ý / khoảng cách với yêu cầu

1. **Bài Cộng đồng chưa có trạng thái chờ duyệt.** Hiện `savePost()` đặt `APPROVED` trực tiếp; bộ lọc từ cấm là kiểm soát tự động, không thay thế quy trình kiểm duyệt nội dung/hình ảnh trước xuất bản.
2. **OPERATOR/ADMIN gắn được gói sự kiện đã công khai vào Cẩm nang; OPERATOR bài Cộng đồng cũng có thể gắn gói.** Cả hai dùng chung `ArticlePackage`, không thêm bảng; public Cẩm nang và Cộng đồng dẫn tới trang gói sự kiện hiện có.
3. **FAQ tự phản hồi không áp dụng cho Cộng đồng.** Tính năng hiện chỉ match FAQ trên bài thuộc luồng nội dung thường/Cẩm nang.
4. **Rating bài và rating dịch vụ là hai dữ liệu khác nhau.** Rating bài thuộc `ArticleComment`; rating chuyến thuộc `TourReview` và ràng buộc theo booking đã hoàn thành.
5. **Reminder review hiện là bản ghi Notification.** Không kết luận là push tới điện thoại nếu chưa xác nhận dịch vụ gửi push/browser đang hoạt động trong môi trường triển khai.
6. **Đăng nhập Google/email dùng chung landing helper:** CUSTOMER về `index`; các vai trò khác về trang theo vai trò, trừ khi có push target hợp lệ cần mở trước.
7. Trang Cẩm nang/Cộng đồng cùng dùng thanh điều hướng công khai, nhưng nội dung/stylesheet của feed vẫn tách riêng. `public-feed.css` dành cho điều hướng dùng chung; `public-guides.css` và `public-community.css` không nên đặt quy tắc làm lệch `.topnav`.
