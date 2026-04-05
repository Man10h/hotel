package com.Man10h.paymentservice.service.impl;

import com.Man10h.paymentservice.model.entity.Payment;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Hex;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@Slf4j
public class VnPayService {

    @Value("${vnpay.tmnCode}")
    private String tmnCode;

    @Value("${vnpay.hashSecret}")
    private String hashSecret;

    @Value("${vnpay.paymentUrl}")
    private String payUrl;

    @Value("${vnpay.returnUrl}")
    private String returnUrl;

    @Value("${vnpay.expireMinutes:15}")
    private long expireMinutes;

    public String createPaymentUrl(Payment payment, HttpServletRequest request) {

        String vnp_TxnRef = payment.getTxnRef();

        String vnp_Amount = BigDecimal.valueOf(payment.getAmount())
            .multiply(BigDecimal.valueOf(100))
            .setScale(0, RoundingMode.HALF_UP)
            .toPlainString();

        String ipAddr = request.getHeader("X-Forwarded-For");
        if (ipAddr == null || ipAddr.isEmpty() || "unknown".equalsIgnoreCase(ipAddr)) {
            ipAddr = request.getHeader("Proxy-Client-IP");
        }
        if (ipAddr == null || ipAddr.isEmpty() || "unknown".equalsIgnoreCase(ipAddr)) {
            ipAddr = request.getRemoteAddr();
        }
        if (ipAddr != null && ipAddr.contains(",")) {
            ipAddr = ipAddr.split(",")[0].trim();
        }

        Map<String, String> vnpParams = new TreeMap<>();
        vnpParams.put("vnp_Version", "2.1.0");
        vnpParams.put("vnp_Command", "pay");
        vnpParams.put("vnp_TmnCode", tmnCode);
        vnpParams.put("vnp_Amount", vnp_Amount);
        vnpParams.put("vnp_CurrCode", "VND");
        vnpParams.put("vnp_TxnRef", vnp_TxnRef);
        vnpParams.put("vnp_OrderInfo", String.valueOf(payment.getBookingId()));
        vnpParams.put("vnp_OrderType", "other");
        vnpParams.put("vnp_Locale", "vn");
        vnpParams.put("vnp_ReturnUrl", returnUrl);
        vnpParams.put("vnp_IpAddr", ipAddr);

        ZoneId vnpZone = ZoneId.of("Asia/Ho_Chi_Minh");
        LocalDateTime now = LocalDateTime.now(vnpZone);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

        String createDate = now.format(formatter);
        vnpParams.put("vnp_CreateDate", createDate);

        String expireDate = now.plusMinutes(expireMinutes).format(formatter);
        vnpParams.put("vnp_ExpireDate", expireDate);

        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();

        for (Map.Entry<String, String> entry : vnpParams.entrySet()) {
            String fieldName = entry.getKey();
            String value = entry.getValue();
            if (value != null && !value.isEmpty()) {
                String encodedFieldName = urlEncode(fieldName);
                String encodedValue = urlEncode(value);

                if (hashData.length() > 0) {
                    hashData.append("&");
                    query.append("&");
                }

                hashData.append(encodedFieldName).append("=").append(encodedValue);
                query.append(encodedFieldName).append("=").append(encodedValue);
            }
        }

        try {
            String secureHash = hmacSHA512(hashSecret, hashData.toString());
            return payUrl + "?" + query + "&vnp_SecureHashType=HmacSHA512"
                + "&vnp_SecureHash=" + secureHash;

        } catch (Exception e) {
            throw new IllegalArgumentException("Error generating VNPAY URL", e);
        }
    }

    public static String hmacSHA512(String key, String data) throws Exception {
        Mac hmac512 = Mac.getInstance("HmacSHA512");
        SecretKeySpec secretKey = new SecretKeySpec(
            key.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
        hmac512.init(secretKey);
        byte[] rawHmac = hmac512.doFinal(
            data.getBytes(StandardCharsets.UTF_8));
        return Hex.encodeHexString(rawHmac);
    }

    public boolean verifySignature(Map<String, String> params) {

        String vnpSecureHash = params.get("vnp_SecureHash");

        if (vnpSecureHash == null) {
            return false;
        }

        Map<String, String> filteredParams = new HashMap<>();

        for (Map.Entry<String, String> entry : params.entrySet()) {

            String key = entry.getKey();

            if (!"vnp_SecureHash".equals(key) && !"vnp_SecureHashType".equals(key)) {
                filteredParams.put(key, entry.getValue());
            }
        }

        try {

            List<String> fieldNames = new ArrayList<>(filteredParams.keySet());
            Collections.sort(fieldNames);

            StringBuilder hashData = new StringBuilder();

            Iterator<String> itr = fieldNames.iterator();

            while (itr.hasNext()) {

                String fieldName = itr.next();
                String value = filteredParams.get(fieldName);

                if (value != null && !value.isEmpty()) {
                    if (hashData.length() > 0) {
                        hashData.append("&");
                    }

                    hashData
                        .append(urlEncode(fieldName))
                        .append("=")
                        .append(urlEncode(value));
                }
            }

            String computedHash = hmacSHA512(hashSecret, hashData.toString());

            return computedHash.equalsIgnoreCase(vnpSecureHash);

        } catch (Exception e) {
            return false;
        }
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
