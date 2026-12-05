package mx.uv.sgps.model.validation;

import mx.uv.sgps.service.exception.BusinessException;

public final class AuthenticationValidator {
    private AuthenticationValidator() {
    }

    public static boolean isValidEmail(String email) {
        return email != null && email.length() <= 255
                && email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }

    public static void validateEmail(String email) throws BusinessException {
        if (!isValidEmail(email)) {
            throw new BusinessException("Ingresa un correo institucional válido.");
        }
    }

    public static void validateLoginPassword(String password) throws BusinessException {
        if (password == null || password.isEmpty() || password.length() > 64) {
            throw new BusinessException("Ingresa una contraseña válida.");
        }
    }

    public static void validateNewPassword(String password, String confirmation)
            throws BusinessException {
        if (password == null || password.length() < 8 || password.length() > 64
                || !password.matches(".*[A-Z].*") || !password.matches(".*[0-9].*")
                || !password.matches(".*[@#$%^&+=!].*")) {
            throw new BusinessException("Usa entre 8 y 64 caracteres, una mayúscula, "
                    + "un número y un símbolo (@#$%^&+=!).");
        }
        if (!password.equals(confirmation)) {
            throw new BusinessException("Las contraseñas no coinciden.");
        }
    }

    public static void validateToken(String token) throws BusinessException {
        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) {
            throw new BusinessException("El token no es válido.");
        }
    }
}
