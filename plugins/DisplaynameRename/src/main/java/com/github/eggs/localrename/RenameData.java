package com.github.eggs.localrename;

public class RenameData {
    public long userId;
    public String displayName;
    public String originalName;

    public RenameData() {
    }

    public RenameData(long userId, String displayName, String originalName) {
        this.userId = userId;
        this.displayName = displayName;
        this.originalName = originalName;
    }
}
