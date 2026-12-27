package com.xiangdian.mall.common;

/**
 * 业务异常：code 为业务错误码（40001 库存不足、42201 售后超期 等），data 为附加数据
 */
public class BizException extends RuntimeException {

    private final int code;
    private final Object data;

    public BizException(int code, String message) {
        this(code, message, null);
    }

    public BizException(int code, String message, Object data) {
        super(message);
        this.code = code;
        this.data = data;
    }

    public int getCode() {
        return code;
    }

    public Object getData() {
        return data;
    }
}
