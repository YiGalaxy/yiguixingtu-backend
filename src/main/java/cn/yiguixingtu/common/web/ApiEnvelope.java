package cn.yiguixingtu.common.web;

import java.util.UUID;

public record ApiEnvelope<T>(String code, String message, T data, String traceId) {

    public static <T> ApiEnvelope<T> success(T data) {
        return new ApiEnvelope<>("OK", "成功", data, newTraceId());
    }

    public static ApiEnvelope<Void> ok() {
        return new ApiEnvelope<>("OK", "成功", null, newTraceId());
    }

    private static String newTraceId() {
        return UUID.randomUUID().toString();
    }
}
