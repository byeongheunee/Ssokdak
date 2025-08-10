package com.ssafy.ssokdak.global.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeUtility;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailSenderService {

    private final JavaMailSender mailSender;

    private final String appName = "쏙닥";

    // 기존 텍스트 이메일 (호환성 유지)
    public void sendEmail(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }

    //HTML 인증 이메일 발송
    public void sendVerificationEmail(String to, String verificationCode) {
        try {
            String subject = String.format("[%s] 이메일 인증코드", appName);
            String htmlContent = createVerificationEmailContent(verificationCode);

            sendHtmlEmail(to, subject, htmlContent);
            log.info("인증 이메일 발송 완료: {}", to);

        } catch (Exception e) {
            log.error("HTML 이메일 발송 실패, 텍스트로 재시도: {}", e.getMessage());
            // 폴백: HTML 실패 시 텍스트 이메일
            sendEmail(to, "[" + appName + "] 이메일 인증코드",
                    "인증코드: " + verificationCode + "\n3분 이내에 입력해주세요.");
        }
    }

    // HTML 이메일 발송 공통 메서드 - 인코딩 문제 수정
    private void sendHtmlEmail(String to, String subject, String htmlContent) throws MessagingException, UnsupportedEncodingException {
        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");

        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlContent, true);
        helper.setFrom(new InternetAddress("ssokdak103@gmail.com", appName, "UTF-8"));

        mailSender.send(message);
    }

    private String createVerificationEmailContent(String verificationCode) {
        // 이모지를 HTML 엔티티로 변경
        String lockEmoji = "&#128272;"; // 🔐

        return """
    <!DOCTYPE html>
    <html lang="ko">
    <head>
        <meta charset="UTF-8">
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>%1$s 이메일 인증</title>
    </head>
    <body style="background-color:#f9fafb; margin:0; padding:0; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,'Noto Sans KR',sans-serif;">
    <table width="100%%" cellpadding="0" cellspacing="0" border="0">
        <tr>
            <td style="padding:40px 20px;">
                <table align="center" width="420" cellpadding="0" cellspacing="0" border="0"
                    style="background-color:#ffffff; border-radius:12px; box-shadow:0 2px 12px rgba(0,0,0,0.08); margin:0 auto; max-width:420px; width:100%%; border:1px solid #e5e7eb;">
                    
                    <!-- 헤더 -->
                    <tr>
                        <td style="background-color:#f8fafc; padding:36px 36px 32px 36px; text-align:center; border-radius:12px 12px 0 0; border-bottom:1px solid #e2e8f0;">
                            <div style="background-color:#1e3a8a; color:white; font-size:12px; padding:6px 14px; border-radius:16px; display:inline-block; margin-bottom:16px; font-weight:500;">
                                %3$s 보안 인증
                            </div>
                            <h1 style="font-size:22px; font-weight:600; color:#1e293b; margin:0 0 6px 0; letter-spacing:-0.2px;">
                                %1$s
                            </h1>
                            <p style="font-size:14px; color:#64748b; margin:0;">
                                이메일 인증
                            </p>
                        </td>
                    </tr>
                    
                    <!-- 메인 콘텐츠 -->
                    <tr>
                        <td style="padding:36px;">
                            <h2 style="font-size:18px; font-weight:500; color:#111827; margin:0 0 8px 0; text-align:center;">
                                인증코드를 입력해주세요
                            </h2>
                            <p style="font-size:14px; color:#6b7280; margin:0 0 32px 0; text-align:center; line-height:1.5;">
                                아래 6자리 코드를 입력해주세요
                            </p>
                            
                            <!-- 인증코드 박스 -->
                            <div style="background-color:#f9fafb; border:2px solid #d1d5db; border-radius:8px; padding:28px; text-align:center; margin:0 0 32px 0;">
                                <div style="color:#6b7280; font-size:11px; margin-bottom:8px; text-transform:uppercase; letter-spacing:1px; font-weight:500;">
                                    인증코드
                                </div>
                                <div style="font-size:28px; font-weight:700; color:#1e3a8a; letter-spacing:4px; font-family:'SF Mono','Monaco','Consolas',monospace;">
                                    %2$s
                                </div>
                                <div style="color:#ef4444; font-size:12px; margin-top:12px; font-weight:500;">
                                    3분 후 만료
                                </div>
                            </div>
                            
                            <!-- 주의사항 -->
                            <div style="background-color:#f9fafb; border-radius:6px; padding:20px;">
                                <h4 style="color:#374151; font-size:14px; font-weight:600; margin:0 0 12px 0;">
                                    주의사항
                                </h4>
                                <ul style="color:#6b7280; font-size:13px; margin:0; padding-left:16px; line-height:1.6;">
                                    <li style="margin-bottom:6px;">이 코드는 본인만 사용하세요</li>
                                    <li style="margin-bottom:6px;">타인과 공유하지 마세요</li>
                                    <li>3분 후 자동으로 만료됩니다</li>
                                </ul>
                            </div>
                        </td>
                    </tr>
                    
                    <!-- 푸터 -->
                    <tr>
                        <td style="background-color:#f9fafb; padding:20px 36px; text-align:center; border-top:1px solid #e5e7eb; border-radius:0 0 12px 12px;">
                            <p style="color:#6b7280; font-size:12px; margin:0 0 4px 0;">
                                문의: <a href="mailto:ssokdaka103@gmail.com" style="color:#1e3a8a; text-decoration:none;">ssokdaka103@gmail.com</a>
                            </p>
                            <p style="color:#9ca3af; font-size:11px; margin:0;">
                                &copy; 2025 %1$s. All rights reserved.
                            </p>
                        </td>
                    </tr>
                </table>
            </td>
        </tr>
    </table>
    </body>
    </html>
    """.formatted(this.appName, verificationCode, lockEmoji);
    }
}