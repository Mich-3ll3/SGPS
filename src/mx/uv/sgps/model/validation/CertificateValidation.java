package mx.uv.sgps.model.validation;

import mx.uv.sgps.model.pojo.CertificateStatus;

public final class CertificateValidation {
    private static final int MAX_COMMENT_LENGTH = 2000;

    private CertificateValidation() {
    }

    public static boolean isValidDecision(CertificateStatus status) {
        return status == CertificateStatus.APROBADA || status == CertificateStatus.RECHAZADA;
    }

    public static boolean isValidComment(String comment) {
        return InputValidation.isNotEmpty(comment)
                && InputValidation.isWithinMaxLength(comment, MAX_COMMENT_LENGTH);
    }
}
