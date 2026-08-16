package com.aidaogou.config;
import com.aidaogou.dto.ApiResponse; import org.springframework.http.*; import org.springframework.web.bind.annotation.*;
@RestControllerAdvice public class ApiExceptionHandler { @ExceptionHandler({IllegalArgumentException.class,IllegalStateException.class}) @ResponseStatus(HttpStatus.BAD_REQUEST) public ApiResponse<?> badRequest(RuntimeException e){return ApiResponse.fail(400,e.getMessage());} @ExceptionHandler(Exception.class) @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR) public ApiResponse<?> error(Exception e){return ApiResponse.fail(500,"服务异常，请稍后重试");} }
