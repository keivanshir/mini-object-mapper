package org.shirkoubian.mapper.exampleClasses;

public enum DepartmentType {
    CIVIL(1, "عمران"),
    COMPUTER_SCIENCE(2, "کامپیوتر"),
    HUMAN_FACULTY(3,  "انسانی"),
    SPORTS(4,  "ورزش");

    private final int code;
    private final String title;

    DepartmentType(int code, String title) {
        this.code = code;
        this.title = title;
    }

    public int getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }
}
