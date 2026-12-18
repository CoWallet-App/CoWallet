package com.ptuddd.cowallet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.ptuddd.cowallet.auth.AuthErrorParser;
import com.ptuddd.cowallet.auth.AuthValidator;
import com.ptuddd.cowallet.auth.GoogleOAuthHelper;
import com.ptuddd.cowallet.core.model.SavingGoal;
import com.ptuddd.cowallet.core.network.TokenAuthenticator;
import com.ptuddd.cowallet.profile.ProfileValidator;
import com.ptuddd.cowallet.saving_goal.SavingGoalIconStore;
import com.ptuddd.cowallet.wallet.WalletUiHelper;

import org.junit.Test;

public class M1ValidatorTest {

    @Test
    public void isValidEmail_validAndInvalidCases() {
        assertTrue(AuthValidator.isValidEmail("khanh@ptit.edu.vn"));
        assertTrue(AuthValidator.isValidEmail(" user.name+1@gmail.com "));
        assertFalse(AuthValidator.isValidEmail(""));
        assertFalse(AuthValidator.isValidEmail("invalid-email"));
        assertFalse(AuthValidator.isValidEmail("user@domain"));
    }

    @Test
    public void isValidPassword_checksMinLength8() {
        assertTrue(AuthValidator.isValidPassword("12345678"));
        assertFalse(AuthValidator.isValidPassword("1234567"));
        assertFalse(AuthValidator.isValidPassword(null));
    }

    @Test
    public void isValidLoginPassword_checksMinLength6() {
        assertTrue(AuthValidator.isValidLoginPassword("123456"));
        assertFalse(AuthValidator.isValidLoginPassword("12345"));
        assertFalse(AuthValidator.isValidLoginPassword(null));
    }

    @Test
    public void isValidOtpCode_checksSixDigits() {
        assertTrue(AuthValidator.isValidOtpCode("482195"));
        assertTrue(AuthValidator.isValidOtpCode(" 000123 "));
        assertFalse(AuthValidator.isValidOtpCode("12345"));
        assertFalse(AuthValidator.isValidOtpCode("1234567"));
        assertFalse(AuthValidator.isValidOtpCode("12ab56"));
        assertFalse(AuthValidator.isValidOtpCode(null));
    }

    @Test
    public void passwordsMatch_checksEquality() {
        assertTrue(AuthValidator.passwordsMatch("secret123", "secret123"));
        assertFalse(AuthValidator.passwordsMatch("secret123", "secret124"));
        assertFalse(AuthValidator.passwordsMatch(null, "secret123"));
    }

    @Test
    public void parseAmount_parsesFormattedAndRejectsInvalid() {
        assertEquals(500_000L, AuthValidator.parseAmount("500.000"));
        assertEquals(1_250_000L, AuthValidator.parseAmount("1,250,000"));
        assertEquals(0L, AuthValidator.parseAmount("0"));
        assertEquals(-1L, AuthValidator.parseAmount(""));
        assertEquals(-1L, AuthValidator.parseAmount("-1000"));
        assertEquals(-1L, AuthValidator.parseAmount("12abc"));
    }

    @Test
    public void savingGoalProgress_calculatesAndCapsAt100() {
        SavingGoal goal = new SavingGoal();
        goal.targetAmount = 10_000_000L;
        goal.currentAmount = 4_500_000L;
        assertEquals(45, goal.getProgressPercent());

        goal.currentAmount = 15_000_000L;
        assertEquals(100, goal.getProgressPercent());

        goal.targetAmount = 0L;
        assertEquals(0, goal.getProgressPercent());
    }

    @Test
    public void googleOAuthPkce_generatesValidVerifierChallengeAndUrl() {
        String verifier = GoogleOAuthHelper.generateCodeVerifier();
        assertEquals(43, verifier.length());
        assertTrue(verifier.matches("^[A-Za-z0-9_-]+$"));

        // RFC 7636 Appendix B S256 test vector
        assertEquals(
                "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
                GoogleOAuthHelper.generateCodeChallenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk")
        );

        String url = GoogleOAuthHelper.buildGoogleAuthorizeUrl("https://demo.supabase.co", "TEST_CHALLENGE");
        assertTrue(url.startsWith("https://demo.supabase.co/auth/v1/authorize?"));
        assertTrue(url.contains("provider=google"));
        assertTrue(url.contains("redirect_to=cowallet%3A%2F%2Fauth-callback"));
        assertTrue(url.contains("code_challenge=TEST_CHALLENGE"));
        assertTrue(url.contains("code_challenge_method=S256"));
    }

    @Test
    public void authErrorParser_translatesCommonErrorsAndDetectsUnconfirmedEmail() {
        assertEquals(
                "Gmail hoặc mật khẩu không chính xác",
                AuthErrorParser.translateMessage("Invalid login credentials")
        );
        assertEquals(
                "Mã xác nhận không đúng hoặc đã hết hạn",
                AuthErrorParser.translateMessage("Token has expired or is invalid")
        );
        assertEquals(
                "Mật khẩu mới phải khác mật khẩu hiện tại",
                AuthErrorParser.translateMessage("New password should be different from the old password")
        );
        assertTrue(AuthErrorParser.isEmailNotConfirmed("Email not confirmed"));
        assertTrue(AuthErrorParser.isEmailNotConfirmed(
                AuthErrorParser.translateMessage("Email not confirmed")
        ));
        assertFalse(AuthErrorParser.isEmailNotConfirmed("Invalid login credentials"));
    }

    @Test
    public void profileValidator_validatesPhoneBankAccountAndFormatsSummary() {
        assertEquals("0912345678", ProfileValidator.normalizePhone(" 0912-345.678 "));
        assertTrue(ProfileValidator.isValidPhone(""));
        assertTrue(ProfileValidator.isValidPhone(null));
        assertTrue(ProfileValidator.isValidPhone("0912 345 678"));
        assertTrue(ProfileValidator.isValidPhone("+84912345678"));
        assertFalse(ProfileValidator.isValidPhone("12345"));
        assertFalse(ProfileValidator.isValidPhone("0912abc678"));

        assertEquals("19035678901234", ProfileValidator.normalizeBankAccount(" 1903 5678 9012 34 "));
        assertTrue(ProfileValidator.isValidBankAccount(""));
        assertTrue(ProfileValidator.isValidBankAccount("0901234567"));
        assertTrue(ProfileValidator.isValidBankAccount("VCB123456"));
        assertFalse(ProfileValidator.isValidBankAccount("12345"));
        assertFalse(ProfileValidator.isValidBankAccount("123456-789"));

        assertEquals("MB Bank • 0901234567", ProfileValidator.formatBankSummary(" MB Bank ", " 0901 234 567 "));
        assertEquals("0901234567", ProfileValidator.formatBankSummary("", "0901234567"));
        assertEquals("", ProfileValidator.formatBankSummary("MB Bank", "   "));
    }

    @Test
    public void walletUiHelper_formatsGroupingAndInfersGoalIcon() {
        assertEquals("15.450.000", WalletUiHelper.formatGrouping(15_450_000L));
        assertEquals("0", WalletUiHelper.formatGrouping(0L));
        assertEquals("0", WalletUiHelper.formatGrouping(-100L));

        assertEquals(SavingGoalIconStore.ICON_LAPTOP, SavingGoalIconStore.inferIconFromName("Mua Laptop mới"));
        assertEquals(SavingGoalIconStore.ICON_TRAVEL, SavingGoalIconStore.inferIconFromName("Du lịch Đà Lạt"));
        assertEquals(SavingGoalIconStore.ICON_HOME, SavingGoalIconStore.inferIconFromName("Tiền thuê nhà"));
        assertEquals(SavingGoalIconStore.ICON_VEHICLE, SavingGoalIconStore.inferIconFromName("Mua xe máy"));
        assertEquals(SavingGoalIconStore.ICON_PIGGY, SavingGoalIconStore.inferIconFromName("Quỹ dự phòng"));
    }

    @Test
    public void tokenAuthenticator_filtersPathsAndExtractsBearerToken() {
        assertTrue(TokenAuthenticator.shouldSkipAutoRefresh("/auth/v1/token"));
        assertTrue(TokenAuthenticator.shouldSkipAutoRefresh("/auth/v1/signup"));
        assertTrue(TokenAuthenticator.shouldSkipAutoRefresh("/auth/v1/logout"));
        assertFalse(TokenAuthenticator.shouldSkipAutoRefresh("/rest/v1/wallets"));
        assertFalse(TokenAuthenticator.shouldSkipAutoRefresh("/rest/v1/rpc/transfer_wallet"));
        assertFalse(TokenAuthenticator.shouldSkipAutoRefresh("/storage/v1/object/avatars/u1/a.jpg"));
        assertFalse(TokenAuthenticator.shouldSkipAutoRefresh("/auth/v1/user"));

        assertEquals("abc.def.ghi", TokenAuthenticator.extractBearerToken("Bearer abc.def.ghi"));
        assertEquals("xyz", TokenAuthenticator.extractBearerToken("bearer   xyz "));
        assertEquals("", TokenAuthenticator.extractBearerToken("Basic 1234"));
        assertEquals("", TokenAuthenticator.extractBearerToken(null));

        assertEquals(
                "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại",
                AuthErrorParser.translateMessage("Invalid Refresh Token: Refresh Token Not Found")
        );
    }
}
