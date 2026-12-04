package cn.yiguixingtu.common.web;

public record ApiError(String code, String message, String traceId, Object data) {
}
