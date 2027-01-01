//--------------------------- MAIN ---------------------------//
//  Filename	:	TemplateServiceImpl.java
//  Purpose		:	Cai dat TemplateService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events
//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.document.service;

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.Booking;
import com.antravel.entity.Departure;
import com.antravel.entity.DmVehicle;
import com.antravel.entity.FormTemplate;
import com.antravel.entity.Tour;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// [BỔ SUNG CỦA LOAN - LIÊN KẾT CHỨC NĂNG]
// Dịch vụ mẫu hợp đồng/email được dùng để tạo hợp đồng cố định theo đơn
// tour, hợp đồng sự kiện dự thảo và email nghiệp vụ.

/**
 * Cài đặt TemplateService. Người phụ trách module document viết code trong file
 * này.
 *
 * @author Project Team
 */
@Stateless
public class TemplateServiceImpl extends AbstractService implements TemplateService {

    private static final String TEMPLATE_PARTNER_CONTRACT = "PARTNER_CONTRACT";

    private static final Set<String> TYPES = Set.of(
            IConstants.TEMPLATE_CONTRACT, TEMPLATE_PARTNER_CONTRACT,
            IConstants.TEMPLATE_CONFIRM_MAIL, IConstants.TEMPLATE_REMIND_MAIL,
            IConstants.TEMPLATE_CANCEL_MAIL, IConstants.TEMPLATE_REFUND_MAIL,
            EVENT_CUSTOMER_CONTRACT, EVENT_REQUEST_RECEIVED_MAIL,
            EVENT_REQUEST_STATUS_MAIL);

    private static final Set<String> CUSTOMER_FIELDS = Set.of(
            "customerName", "tourName", "startDate", "amount",
            "plateNumber");

    private static final Set<String> EVENT_FIELDS = Set.of(
            "customerName", "customerEmail", "customerPhone", "requestCode",
            "packageName", "eventType", "eventDate", "guestCount",
            "locationName", "packageDescription", "basePrice",
            "priceDisclaimer", "customerNote", "statusLabel", "generatedAt");

    private static final Set<String> PARTNER_FIELDS = Set.of(
            "partnerName", "partnerTaxCode", "partnerAddress",
            "partnerPhone", "partnerEmail", "partnerField");

    private static final Pattern FIELD = Pattern.compile("\\{\\{(\\w+)\\}\\}");

    private static final Map<String, String> CUSTOMER_SAMPLE = Map.of(
            "customerName", "Nguyễn Văn A",
            "tourName", "Phú Quốc 3 ngày 2 đêm",
            "startDate", "20/01/2027",
            "amount", "5.400.000 đ",
            "plateNumber", "65A-123.45");

    private static final Map<String, String> PARTNER_SAMPLE = Map.of(
            "partnerName", "Công ty TNHH Vận Tải Du Lịch Phương Nam",
            "partnerTaxCode", "1801234567",
            "partnerAddress", "123 Đường 30/4, Ninh Kiều, Cần Thơ",
            "partnerPhone", "0292 3888 999",
            "partnerEmail", "hopdong@phuongnamtravel.vn",
            "partnerField", "Vận chuyển / Xe du lịch");

    private static final Map<String, String> EVENT_SAMPLE = Map.ofEntries(
            Map.entry("customerName", "Nguyễn Văn A"),
            Map.entry("customerEmail", "khach@example.com"),
            Map.entry("customerPhone", "0900000000"),
            Map.entry("requestCode", "YCG-1001"),
            Map.entry("packageName", "Tiệc sinh nhật trọn gói"),
            Map.entry("eventType", "Sinh nhật"),
            Map.entry("eventDate", "20/01/2027 18:00"),
            Map.entry("guestCount", "30"),
            Map.entry("locationName", "Cần Thơ"),
            Map.entry("packageDescription", "Trang trí và phục vụ tiệc"),
            Map.entry("basePrice", "5.000.000 ₫"),
            Map.entry("priceDisclaimer",
                    "Giá niêm yết tham khảo, chưa phải giá thương lượng."),
            Map.entry("customerNote", ""),
            Map.entry("statusLabel", "Đã tiếp nhận"),
            Map.entry("generatedAt", "01/01/2027 18:00"));

    @Override
    public List<FormTemplate> findTemplates(String templateType) {
        boolean all = templateType == null || templateType.isEmpty();
        String jpql = all
                ? "SELECT t FROM FormTemplate t ORDER BY t.templateType, t.templateId"
                : "SELECT t FROM FormTemplate t WHERE t.templateType = :type ORDER BY t.templateType, t.templateId";
        var query = em.createQuery(jpql, FormTemplate.class);
        if (!all) {
            query.setParameter("type", templateType);
        }
        return query.getResultList();
    }

    @Override
    public FormTemplate saveTemplate(FormTemplate t) {
        t.setTemplateName(trim(t.getTemplateName()));
        t.setSubject(trim(t.getSubject()));
        t.setContent(trim(t.getContent()));

        String type = t.getTemplateType();
        check(type != null && TYPES.contains(type), "Hãy chọn loại biểu mẫu.");
        check(t.getTemplateName() != null, "Hãy nhập tên biểu mẫu.");
        check(t.getContent() != null, "Nội dung không được để trống.");

        boolean isPartner = TEMPLATE_PARTNER_CONTRACT.equals(type);
        boolean isContract = IConstants.TEMPLATE_CONTRACT.equals(type)
                || isPartner || EVENT_CUSTOMER_CONTRACT.equals(type);

        check(isContract || t.getSubject() != null, "Thư email cần có tiêu đề.");
        if (isContract) {
            t.setSubject(null);
        }

        checkFields(t.getSubject(), type);
        checkFields(t.getContent(), type);

        FormTemplate saved = em.merge(t);
        em.flush();
        if (Boolean.TRUE.equals(saved.getIsActive())) {
            deactivateOthers(saved.getTemplateType(), saved.getTemplateId());
        }
        return saved;
    }

    @Override
    public void changeActive(Integer templateId, boolean active) {
        FormTemplate t = require(FormTemplate.class, templateId, "Không tìm thấy biểu mẫu.");
        t.setIsActive(active);
        if (active) {
            deactivateOthers(t.getTemplateType(), templateId);
        }
    }

    @Override
    public void deleteTemplate(Integer templateId) {
        FormTemplate t = require(FormTemplate.class, templateId, "Không tìm thấy biểu mẫu.");
        check(!Boolean.TRUE.equals(t.getIsActive()),
                "Không thể xóa biểu mẫu đang sử dụng. Vui lòng tắt trạng thái trước khi xóa.");

        Long usedCount = em.createQuery(
                "SELECT COUNT(d) FROM BookingDocument d WHERE d.templateId = :id", Long.class)
                .setParameter("id", templateId)
                .getSingleResult();
        check(usedCount == 0,
                "Biểu mẫu đã được dùng để xuất tài liệu cho khách hàng nên không thể xóa. Hãy giữ ở trạng thái Tắt.");

        em.remove(t);
        em.flush();
    }

    @Override
    public String previewTemplate(Integer templateId) {
        FormTemplate t = require(FormTemplate.class, templateId, "Không tìm thấy biểu mẫu.");
        Map<String, String> sample = TEMPLATE_PARTNER_CONTRACT.equals(
                t.getTemplateType()) ? PARTNER_SAMPLE
                : isEventTemplate(t.getTemplateType())
                        ? EVENT_SAMPLE : CUSTOMER_SAMPLE;
        String body = render(t.getContent(), sample);
        return t.getSubject() == null ? body
                : "Tiêu đề: " + render(t.getSubject(), sample) + "\n\n" + body;
    }

    @Override
    public String fillTemplate(Integer templateId, Integer bookingId) {
        // [EMAIL-AUTO][LOAN] Điền dữ liệu thật của booking vào mẫu email.
        // Các trường hiện hỗ trợ: customerName, tourName, startDate, amount,
        // plateNumber.
        Booking booking = bookingId == null ? null
                : em.find(Booking.class, bookingId);
        check(booking != null, "Không tìm thấy đơn đặt tour.");

        Map<String, String> values = new HashMap<>();
        String customerName = booking.getContactName();
        if ((customerName == null || customerName.trim().isEmpty())
                && booking.getCustomerId() != null) {
            UserAccount customer = em.find(UserAccount.class,
                    booking.getCustomerId());
            if (customer != null) {
                customerName = customer.getFullName();
            }
        }
        values.put("customerName",
                customerName == null ? "" : customerName.trim());

        Departure departure = booking.getDepartureId() == null ? null
                : em.find(Departure.class, booking.getDepartureId());
        Tour tour = departure == null || departure.getTourId() == null ? null
                : em.find(Tour.class, departure.getTourId());
        values.put("tourName",
                tour == null || tour.getTourName() == null
                        ? "" : tour.getTourName());
        values.put("startDate", departure == null
                || departure.getStartAt() == null ? ""
                : departure.getStartAt().format(
                        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        DmVehicle vehicle = departure == null
                || departure.getVehicleId() == null ? null
                : em.find(DmVehicle.class, departure.getVehicleId());
        values.put("plateNumber", vehicle == null
                || vehicle.getPlateNumber() == null ? ""
                : vehicle.getPlateNumber());
        values.put("amount", booking.getTotalAmount() == null ? ""
                : booking.getTotalAmount().setScale(0).toPlainString() + " đ");
        return fillTemplate(templateId, values);
    }

    @Override
    public String fillTemplate(Integer templateId, Map<String, String> values) {
        FormTemplate t = require(FormTemplate.class, templateId, "Không tìm thấy biểu mẫu.");
        Map<String, String> safeValues = (values == null) ? Map.of() : values;
        String body = render(t.getContent(), safeValues);
        return t.getSubject() == null
                ? body
                : "Tiêu đề: " + render(t.getSubject(), safeValues) + "\n\n" + body;
    }
    // Thêm ngay dưới hàm fillTemplate(Integer templateId, Map<String, String> values)

    @Override
    public FormTemplate getActiveTemplateByType(String templateType) {
        if (templateType == null || templateType.trim().isEmpty()) {
            return null;
        }
        List<FormTemplate> list = em.createQuery(
                "SELECT t FROM FormTemplate t "
                + "WHERE t.templateType = :type AND t.isActive = true "
                + "ORDER BY t.templateId DESC", FormTemplate.class)
                .setParameter("type", templateType.trim())
                .setMaxResults(1)
                .getResultList();
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public String fillActiveTemplate(String templateType, Map<String, String> values) {
        FormTemplate active = getActiveTemplateByType(templateType);
        if (active == null) {
            return null;
        }
        return fillTemplate(active.getTemplateId(), values);
    }

    private void deactivateOthers(String type, Integer keepId) {
        em.createQuery("UPDATE FormTemplate t SET t.isActive = false WHERE t.templateType = :type AND t.templateId <> :id")
                .setParameter("type", type)
                .setParameter("id", keepId)
                .executeUpdate();
    }

    private void checkFields(String text, String type) {
        if (text == null) {
            return;
        }
        boolean isPartner = TEMPLATE_PARTNER_CONTRACT.equals(type);
        boolean isEvent = isEventTemplate(type);
        Set<String> allowed = isPartner ? PARTNER_FIELDS
                : isEvent ? EVENT_FIELDS : CUSTOMER_FIELDS;
        Set<String> unknown = new LinkedHashSet<>();
        Matcher m = FIELD.matcher(text);
        while (m.find()) {
            if (!allowed.contains(m.group(1))) {
                unknown.add("{{" + m.group(1) + "}}");
            }
        }
        String hint = isPartner
                ? "{{partnerName}}, {{partnerTaxCode}}, {{partnerAddress}}, {{partnerPhone}}, {{partnerEmail}}, {{partnerField}}"
                : isEvent
                        ? "{{customerName}}, {{customerEmail}}, {{customerPhone}}, {{requestCode}}, {{packageName}}, {{eventType}}, {{eventDate}}, {{guestCount}}, {{locationName}}, {{packageDescription}}, {{basePrice}}, {{priceDisclaimer}}, {{customerNote}}, {{statusLabel}}, {{generatedAt}}"
                : "{{customerName}}, {{tourName}}, {{startDate}}, {{amount}}, {{plateNumber}}";
        check(unknown.isEmpty(), "Trường không hợp lệ: " + unknown + ". Chỉ dùng " + hint + ".");
    }

    private boolean isEventTemplate(String type) {
        return EVENT_CUSTOMER_CONTRACT.equals(type)
                || EVENT_REQUEST_RECEIVED_MAIL.equals(type)
                || EVENT_REQUEST_STATUS_MAIL.equals(type);
    }

    private String render(String text, Map<String, String> values) {
        String result = text;
        for (Map.Entry<String, String> e : values.entrySet()) {
            result = result.replace("{{" + e.getKey() + "}}", e.getValue());
        }
        return result;
    }

    private String trim(String text) {
        return text == null || text.trim().isEmpty() ? null : text.trim();
    }
}
