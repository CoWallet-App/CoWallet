# Mẫu Gmail Tiếng Việt cho Supabase Auth (CoWallet)

> **Chuẩn Gmail HTML (`<table>` + inline CSS)** — không chứa link bấm xác nhận, hiển thị trực tiếp **mã OTP 6 chữ số** (`{{ .Token }}`).  
> Dán vào **Supabase Dashboard → Authentication → Emails** tương ứng với từng loại, và đặt **Email OTP Length = `6`** tại **Authentication → Sign In / Providers → Email**.

---

## 1. Confirm sign up (Mẫu Gmail đăng ký tài khoản)

**Subject heading:**
```text
[cowallet] Mã xác nhận đăng ký tài khoản
```

**Message body (Source):**
```html
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" bgcolor="#FFF9FB" style="background-color:#FFF9FB; padding:28px 12px; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Arial,sans-serif;">
  <tr>
    <td align="center">
      <table role="presentation" width="480" cellpadding="0" cellspacing="0" border="0" bgcolor="#FFFFFF" style="max-width:480px; width:100%; background-color:#FFFFFF; border:1px solid #F1DFE5; border-radius:16px;">
        <tr>
          <td bgcolor="#FFF0F4" style="background-color:#FFF0F4; padding:20px 24px; border-bottom:1px solid #F1DFE5;">
            <span style="font-size:24px; font-weight:800; color:#FF628B;">co</span><span style="font-size:24px; font-weight:800; color:#1A2138;">wallet</span>
          </td>
        </tr>
        <tr>
          <td style="padding:24px; color:#1A2138;">
            <h2 style="margin:0 0 10px 0; font-size:20px; font-weight:700; color:#1A2138;">Chào mừng bạn đến với cowallet!</h2>
            <p style="margin:0 0 18px 0; font-size:14px; line-height:1.6; color:#475569;">
              Cảm ơn bạn đã đăng ký tài khoản. Vui lòng nhập mã xác nhận 6 chữ số bên dưới vào ứng dụng để hoàn tất:
            </p>
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="margin:16px 0;">
              <tr>
                <td align="center" bgcolor="#FFF0F4" style="background-color:#FFF0F4; border:2px solid #FF628B; border-radius:12px; padding:16px;">
                  <span style="font-size:32px; font-weight:800; letter-spacing:10px; color:#1A2138; font-family:monospace,Arial,sans-serif;">{{ .Token }}</span>
                </td>
              </tr>
            </table>
            <p style="margin:14px 0 0 0; font-size:12px; line-height:1.5; color:#64748B;">
              Mã có hiệu lực trong 5 phút. Không chia sẻ mã này với bất kỳ ai.
            </p>
          </td>
        </tr>
        <tr>
          <td align="center" bgcolor="#FFF9FB" style="background-color:#FFF9FB; padding:12px 24px; font-size:11px; color:#94A3B8; border-top:1px solid #F1DFE5;">
            © 2026 cowallet • Ứng dụng Quỹ Nhóm &amp; Cá Nhân
          </td>
        </tr>
      </table>
    </td>
  </tr>
</table>
```

---

## 2. Reset password (Mẫu Gmail khôi phục mật khẩu)

**Subject heading:**
```text
[cowallet] Mã khôi phục mật khẩu của bạn
```

**Message body (Source):**
```html
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" bgcolor="#FFF9FB" style="background-color:#FFF9FB; padding:28px 12px; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Arial,sans-serif;">
  <tr>
    <td align="center">
      <table role="presentation" width="480" cellpadding="0" cellspacing="0" border="0" bgcolor="#FFFFFF" style="max-width:480px; width:100%; background-color:#FFFFFF; border:1px solid #F1DFE5; border-radius:16px;">
        <tr>
          <td bgcolor="#FFF0F4" style="background-color:#FFF0F4; padding:20px 24px; border-bottom:1px solid #F1DFE5;">
            <span style="font-size:24px; font-weight:800; color:#FF628B;">co</span><span style="font-size:24px; font-weight:800; color:#1A2138;">wallet</span>
          </td>
        </tr>
        <tr>
          <td style="padding:24px; color:#1A2138;">
            <h2 style="margin:0 0 10px 0; font-size:20px; font-weight:700; color:#1A2138;">Khôi phục mật khẩu</h2>
            <p style="margin:0 0 18px 0; font-size:14px; line-height:1.6; color:#475569;">
              Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản của bạn. Nhập mã OTP 6 chữ số bên dưới vào ứng dụng để tiếp tục:
            </p>
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="margin:16px 0;">
              <tr>
                <td align="center" bgcolor="#FFF0F4" style="background-color:#FFF0F4; border:2px solid #FF628B; border-radius:12px; padding:16px;">
                  <span style="font-size:32px; font-weight:800; letter-spacing:10px; color:#1A2138; font-family:monospace,Arial,sans-serif;">{{ .Token }}</span>
                </td>
              </tr>
            </table>
            <p style="margin:14px 0 0 0; font-size:12px; line-height:1.5; color:#64748B;">
              Mã có hiệu lực trong 5 phút. Nếu không phải bạn yêu cầu, hãy bỏ qua thư này và giữ an toàn cho tài khoản.
            </p>
          </td>
        </tr>
        <tr>
          <td align="center" bgcolor="#FFF9FB" style="background-color:#FFF9FB; padding:12px 24px; font-size:11px; color:#94A3B8; border-top:1px solid #F1DFE5;">
            © 2026 cowallet • Ứng dụng Quỹ Nhóm &amp; Cá Nhân
          </td>
        </tr>
      </table>
    </td>
  </tr>
</table>
```

---

## 3. Magic Link / OTP (Mẫu Gmail xác thực đăng nhập)

**Subject heading:**
```text
[cowallet] Mã xác thực đăng nhập của bạn
```

**Message body (Source):**
```html
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" bgcolor="#FFF9FB" style="background-color:#FFF9FB; padding:28px 12px; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Arial,sans-serif;">
  <tr>
    <td align="center">
      <table role="presentation" width="480" cellpadding="0" cellspacing="0" border="0" bgcolor="#FFFFFF" style="max-width:480px; width:100%; background-color:#FFFFFF; border:1px solid #F1DFE5; border-radius:16px;">
        <tr>
          <td bgcolor="#FFF0F4" style="background-color:#FFF0F4; padding:20px 24px; border-bottom:1px solid #F1DFE5;">
            <span style="font-size:24px; font-weight:800; color:#FF628B;">co</span><span style="font-size:24px; font-weight:800; color:#1A2138;">wallet</span>
          </td>
        </tr>
        <tr>
          <td style="padding:24px; color:#1A2138;">
            <h2 style="margin:0 0 10px 0; font-size:20px; font-weight:700; color:#1A2138;">Xác thực đăng nhập</h2>
            <p style="margin:0 0 18px 0; font-size:14px; line-height:1.6; color:#475569;">
              Chúng tôi nhận được yêu cầu đăng nhập vào tài khoản của bạn. Nhập mã OTP 6 chữ số bên dưới để tiếp tục:
            </p>
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="margin:16px 0;">
              <tr>
                <td align="center" bgcolor="#FFF0F4" style="background-color:#FFF0F4; border:2px solid #FF628B; border-radius:12px; padding:16px;">
                  <span style="font-size:32px; font-weight:800; letter-spacing:10px; color:#1A2138; font-family:monospace,Arial,sans-serif;">{{ .Token }}</span>
                </td>
              </tr>
            </table>
            <p style="margin:14px 0 0 0; font-size:12px; line-height:1.5; color:#64748B;">
              Mã có hiệu lực trong 5 phút. Nếu không phải bạn, hãy bỏ qua thư này và đổi mật khẩu ngay.
            </p>
          </td>
        </tr>
        <tr>
          <td align="center" bgcolor="#FFF9FB" style="background-color:#FFF9FB; padding:12px 24px; font-size:11px; color:#94A3B8; border-top:1px solid #F1DFE5;">
            © 2026 cowallet • Ứng dụng Quỹ Nhóm &amp; Cá Nhân
          </td>
        </tr>
      </table>
    </td>
  </tr>
</table>
```
