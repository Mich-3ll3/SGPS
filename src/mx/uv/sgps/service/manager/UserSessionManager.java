package mx.uv.sgps.service.manager;

import mx.uv.sgps.model.pojo.User;

public final class UserSessionManager {
    
    private static User currentUser;

    private UserSessionManager() {
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static void logout() {
        currentUser = null;
    }
}
