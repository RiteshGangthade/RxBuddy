package com.rxbuddy.common.security;

public final class StoreContext {

    private static final ThreadLocal<Long> CURRENT_STORE = new ThreadLocal<>();
    private static final ThreadLocal<String> CURRENT_ROLE = new ThreadLocal<>();

    private StoreContext() {}

    public static void setStoreId(Long storeId) {
        CURRENT_STORE.set(storeId);
    }

    public static Long getStoreId() {
        return CURRENT_STORE.get();
    }

    public static void setRoleCode(String roleCode) {
        CURRENT_ROLE.set(roleCode);
    }

    public static String getRoleCode() {
        return CURRENT_ROLE.get();
    }

    public static boolean isStoreScoped() {
        String role = CURRENT_ROLE.get();
        return role != null && !role.equals("SUPER_ADMIN") && !role.equals("ADMIN");
    }

    public static void clear() {
        CURRENT_STORE.remove();
        CURRENT_ROLE.remove();
    }
}
