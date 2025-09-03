package com.smu.capstone.global;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class CustomExceptionHandler {

    @ExceptionHandler(BaseException.class)
    protected ResponseEntity<BaseResponse<?>> handleCustomException(BaseException exception) {
        BaseResponseStatus status = exception.getStatus();
        return ResponseEntity
                .status(status.getHttpStatus())  // 실제 HTTP 상태 코드 적용
                .body(new BaseResponse<>(status));  // JSON 본문
    }

    // 예상 못한 예외도 보호 (선택)
    @ExceptionHandler(Exception.class)
    protected ResponseEntity<BaseResponse<?>> handleGeneralException(Exception exception) {
        exception.printStackTrace(); // 로그용
        return ResponseEntity
                .status(BaseResponseStatus.SERVER_ERROR.getHttpStatus())
                .body(new BaseResponse<>(BaseResponseStatus.SERVER_ERROR));
    }
}
