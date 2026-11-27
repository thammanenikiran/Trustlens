package com.trustlens.auth.service;

import com.trustlens.auth.dto.*;
import com.trustlens.user.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public interface AuthService {
    UserResponse register(RegisterRequest request, HttpServletRequest httpRequest);
    UserResponse login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse);
    void logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse);
    UserResponse getCurrentUser();
    void verifyEmail(VerifyEmailRequest request, HttpServletRequest httpRequest);
    void resendVerification(ResendVerificationRequest request, HttpServletRequest httpRequest);
    void forgotPassword(ForgotPasswordRequest request, HttpServletRequest httpRequest);
    void resetPassword(ResetPasswordRequest request, HttpServletRequest httpRequest);
}
