package pro.bakoai.apipvittransaction.core.exceptions;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Slf4j
@RestControllerAdvice
public class ExceptionMappers {

    @ExceptionHandler(value = BaseException.class)
    protected ResponseEntity<ErrorResponse> mapException(BaseException e, HttpServletRequest request) {
        ErrorResponse error = e.errorResponse;
        error.setPath(request.getRequestURI());

        log.error("Error ", e);

        return ResponseEntity
                .status(error.getHttpStatusCode())
                .body(error);
    }

    @ExceptionHandler(value = Exception.class)
    protected ResponseEntity<ErrorResponse> mapException(Throwable e, HttpServletRequest request) {
        ErrorEnum errorEnum = ErrorEnum.INTERNAL_SERVER_ERROR;

        printTrace(e);

        ErrorResponse error = ErrorResponse.builder()
                .dateTime(LocalDateTime.now())
                .httpStatusCode(errorEnum.getHttpStatusCode())
                .errorCode(errorEnum.getCode())
                .error(errorEnum.getType())
                .message(errorEnum.getMessage())
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(errorEnum.getHttpStatusCode())
                .body(error);
    }


    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Object> handleMethodeArgumentNotValid(MethodArgumentNotValidException e, HttpServletRequest request) {
        ErrorEnum errorEnum = ErrorEnum.CONSTRAINT_VIOLATION;
        Set<String> validationErrors = new HashSet<>();

        e.getBindingResult().getAllErrors()
                .forEach(error -> validationErrors.add(error.getDefaultMessage()));

        ErrorResponse error = ErrorResponse.builder()
                .dateTime(LocalDateTime.now())
                .error(errorEnum.getType())
                .errorCode(errorEnum.getCode())
                .validationErrors(validationErrors)
                .path(request.getRequestURI())
                .build();

        printTrace(e);

        return ResponseEntity
                .status(errorEnum.getHttpStatusCode())
                .body(error);
    }

    @ExceptionHandler(value = GimacException.class)
    public ResponseEntity<GimacErrorResponse> map(GimacException e) {
        GimacErrorResponse response = GimacErrorResponse.builder()
                .error(e.getError())
                .errorDescription(e.getError_description())
                .build();

        log.error("Error {} : {}", e.getError(), response.getErrorDescription());

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(response);
    }



    private void printTrace(Throwable exception) {
        String trace = ExceptionUtils.getStackTrace(exception);
        log.error(trace);
    }


}