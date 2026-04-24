package com.mall.agent.model;

import lombok.Data;

@Data
public class ApiResponse<T> {
    private int code;
    private String msg;
    private T data;

    public static <T> ApiResponse<T> success(T data) {
        ApiResponse<T> resp = new ApiResponse<>();
        resp.setCode(200);
        resp.setMsg("Success");
        resp.setData(data);
        return resp;
    }

    public static ApiResponse<?> error(int code, String msg) {
        ApiResponse<?> resp = new ApiResponse<>();
        resp.setCode(code);
        resp.setMsg(msg);
        return resp;
    }
}
