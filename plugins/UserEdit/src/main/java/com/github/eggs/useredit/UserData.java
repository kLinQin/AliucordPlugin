package com.github.eggs.useredit;

import java.util.HashMap;
import java.util.Map;

public class UserData {
    public long userId;
    public String displayName;

    public UserData() {
    }

    public UserData(long userId) {
        this.userId = userId;
    }

    public boolean isEmpty() {
        return isBlank(displayName);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("displayName", displayName);
        return m;
    }

    public static UserData fromMap(long id, Map<String, ?> m) {
        UserData d = new UserData(id);
        if (m == null) return d;
        d.displayName = str(m.get("displayName"));
        return d;
    }

    private static String str(Object o) {
        return o == null ? null : o.toString();
    }
}
