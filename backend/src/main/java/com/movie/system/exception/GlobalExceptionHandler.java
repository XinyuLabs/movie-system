package com.movie.system.exception;

import com.movie.system.common.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// 这是一个全局的异常拦截器，Controller 抛出的任何异常都会经过这里，返回值自动转 JSON
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 处理参数校验失败（@Valid 触发的）
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidation(MethodArgumentNotValidException e) {
        // 从异常里提取出具体的错误消息
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(field -> field.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("参数校验失败");
        // 拿到校验结果 -> 获取错误信息 -> 拼接错误信息
        return Result.badRequest(message);
    }

    // 处理业务逻辑错误（参数不合法、座位冲突等）
    @ExceptionHandler(IllegalArgumentException.class)
    public Result<Void> handleIllegalArgument(IllegalArgumentException e) {
        return Result.badRequest(e.getMessage());
    }

    // 兜底：处理其他所有未捕获的异常
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("服务器内部异常", e); // 记录异常堆栈，方便排查
        return Result.serverError("服务器内部错误");
    }
}
