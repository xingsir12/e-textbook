package ru.xing.springcourse.util;

public class FileUtils {

    public static String getStatusClass(String status) {
        if (status == null) return "bg-secondary";

        return switch (status) {
            case "PENDING" -> "bg-warning";
            case "ACCEPTED" -> "bg-success";
            case "REJECTED" -> "bg-danger";
            case "UNDER_REVIEW" -> "bg-info";
            case "NEEDS_REVISION" -> "bg-warning";
            default -> "bg-secondary";
        };
    }
}
