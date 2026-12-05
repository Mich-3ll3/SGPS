package mx.uv.sgps.controller;

import mx.uv.sgps.model.pojo.TokenPurpose;

public class ForgotPasswordDashboardController extends AccountAccessDashboardController {
    @Override
    protected TokenPurpose getPurpose() {
        return TokenPurpose.RECOVERY;
    }
}
