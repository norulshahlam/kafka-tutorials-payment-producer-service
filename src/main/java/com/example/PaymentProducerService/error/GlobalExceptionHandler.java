package com.example.PaymentProducerService.error;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * @author NORUL
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {


    /**
     * For all other unexpected exceptions
     *
     * @param req Request object
     * @param e   Exception message
     * @return Response object
     */

    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler({Exception.class})
    @ResponseBody
    public PaymentServiceException handleBaseException(HttpServletRequest req, Exception e) {
        log.error("Error: \n{}", e);
        String errorMessage = e.getMessage();
        String endpoint = req.getRequestURI();
        log.error("\nrequestUrl : {}, \noccurred an error : {}, \ndetail : {}", endpoint, errorMessage, e.getLocalizedMessage());
        return new PaymentServiceException(errorMessage);
    }
}
